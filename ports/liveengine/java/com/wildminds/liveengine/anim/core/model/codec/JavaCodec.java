package com.wildminds.liveengine.anim.core.model.codec;

import java.io.ByteArrayOutputStream;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import com.wildminds.liveengine.anim.core.clip.Clip;
import com.wildminds.liveengine.anim.core.clip.ClipSource;
import com.wildminds.liveengine.anim.core.model.Model;
import com.wildminds.liveengine.anim.core.model.Names;
import com.wildminds.liveengine.anim.core.model.RigFile;
import com.wildminds.liveengine.anim.core.molang.Node;
import com.wildminds.liveengine.anim.core.rig.Rig;
import com.wildminds.liveengine.anim.core.rig.RigBone;
import com.wildminds.liveengine.anim.core.rig.RigHelper;
import com.wildminds.liveengine.anim.core.rig.RigSocket;

final class JavaCodec implements ModelCodec {
   static final JavaCodec INSTANCE = new JavaCodec();
   private static final int NONE = 65535;
   private static final int NONCE = 12;
   private static final int TAG_BITS = 128;
   private static final int HEADER = 24;
   private static final int MAX_PLAIN = 67108864;
   private static final String CIPHER = "AES/GCM/NoPadding";

   private JavaCodec() {
   }

   private static byte[] frame(int magic, long seed, long rigHash, ByteSink body) {
      byte[] plain = body.toArray();

      try {
         byte[] nonce = ModelKey.nonce(magic, seed, plain, 12);
         ByteSink head = new ByteSink();
         head.u32(magic);
         head.u16(2);
         head.u16(0);
         head.bytes(nonce);
         head.u32(plain.length);
         byte[] header = head.toArray();
         Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
         cipher.init(1, ModelKey.cipher(magic), new GCMParameterSpec(128, nonce));
         cipher.updateAAD(associated(header, rigHash));
         ByteSink out = new ByteSink();
         out.bytes(header);
         out.bytes(cipher.doFinal(deflate(plain)));
         return out.toArray();
      } catch (GeneralSecurityException var12) {
         throw new IllegalStateException("the compiled file could not be sealed", var12);
      }
   }

   private static Map<String, ByteSource> body(byte[] bytes, int magic, long rigHash, String what, String refusal) {
      ByteSource in = new ByteSource(bytes);
      if (bytes.length >= 40 && in.u32() == magic) {
         int version = in.u16();
         if (version != 2) {
            throw new IllegalArgumentException("a compiled " + what + " of format " + version + "; this engine reads 2: export it again");
         } else {
            in.u16();
            byte[] nonce = in.bytes(12);
            int plainLength = in.u32();
            if (plainLength >= 0 && plainLength <= 67108864) {
               try {
                  Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                  cipher.init(2, ModelKey.cipher(magic), new GCMParameterSpec(128, nonce));
                  cipher.updateAAD(associated(Arrays.copyOf(bytes, 24), rigHash));
                  byte[] packed = cipher.doFinal(bytes, 24, bytes.length - 24);
                  return new ByteSource(inflate(packed, plainLength)).sections();
               } catch (DataFormatException | RuntimeException | GeneralSecurityException var12) {
                  throw new IllegalArgumentException(refusal);
               }
            } else {
               throw new IllegalArgumentException(refusal);
            }
         }
      } else {
         throw new IllegalArgumentException("not a compiled " + what);
      }
   }

   private static byte[] associated(byte[] header, long rigHash) {
      ByteSink out = new ByteSink();
      out.bytes(header);
      out.u64(rigHash);
      return out.toArray();
   }

   private static byte[] deflate(byte[] plain) {
      Deflater deflater = new Deflater(9);
      deflater.setInput(plain);
      deflater.finish();
      ByteArrayOutputStream out = new ByteArrayOutputStream(plain.length / 2 + 64);
      byte[] chunk = new byte[8192];

      while (!deflater.finished()) {
         out.write(chunk, 0, deflater.deflate(chunk));
      }

      deflater.end();
      return out.toByteArray();
   }

   private static byte[] inflate(byte[] packed, int plainLength) throws DataFormatException {
      Inflater inflater = new Inflater();

      byte[] var9;
      try {
         inflater.setInput(packed);
         byte[] plain = new byte[plainLength];
         int read = 0;

         while (read < plainLength) {
            int n = inflater.inflate(plain, read, plainLength - read);
            if (n == 0 && (inflater.finished() || inflater.needsInput() || inflater.needsDictionary())) {
               break;
            }

            read += n;
         }

         if (read != plainLength || !inflater.finished()) {
            throw new DataFormatException("the body is not its length");
         }

         var9 = plain;
      } finally {
         inflater.end();
      }

      return var9;
   }

   private static ByteSource section(Map<String, ByteSource> sections, String id) {
      ByteSource s = sections.get(id);
      if (s == null) {
         throw new IllegalArgumentException("no " + id + " section");
      } else {
         return s;
      }
   }

   @Override
   public byte[] writeRig(Rig rig, List<ClipSource> clips, long seed) {
      ByteSink names = new ByteSink();
      names.varint(rig.size());

      for (RigBone bone : rig.bones()) {
         names.text(bone.name());
      }

      ByteSink bones = new ByteSink();
      bones.u16(rig.size());

      for (RigBone bone : rig.bones()) {
         bones.u16(bone.parent() < 0 ? '\uffff' : bone.parent());
         bones.f32(bone.pivotX());
         bones.f32(bone.pivotY());
         bones.f32(bone.pivotZ());
         bones.f32(bone.restX());
         bones.f32(bone.restY());
         bones.f32(bone.restZ());
         bones.u8(bone.helper() ? 1 : 0);
         bones.u64(Names.hash(bone.name()));
      }

      ByteSink helpers = new ByteSink();
      helpers.u16(rig.helpers().size());

      for (RigHelper helper : rig.helpers()) {
         helpers.u16(helper.bone());
         helpers.u8(helper.kind());
         helpers.f32(helper.factor());
      }

      ByteSink sockets = new ByteSink();
      sockets.u16(rig.sockets().size());

      for (RigSocket socket : rig.sockets()) {
         sockets.text(socket.name());
         sockets.u64(socket.hash());
         sockets.u16(socket.bone());
         sockets.f32(socket.positionX());
         sockets.f32(socket.positionY());
         sockets.f32(socket.positionZ());
         sockets.f32(socket.rotationX());
         sockets.f32(socket.rotationY());
         sockets.f32(socket.rotationZ());
         sockets.f32(socket.rotationW());
      }

      ByteSink hash = new ByteSink();
      hash.u64(skeletonHash(names, bones, helpers, sockets));
      List<Node> pool = new ArrayList<>();
      ByteSink clipSink = new ByteSink();
      clipSink.varint(clips.size());

      for (ClipSource clip : clips) {
         clipSink.text(clip.name());
         clipSink.f64(clip.length());
         clipSink.u8(clip.loop().ordinal());
         clipSink.varint(clip.sounds().size());

         for (Clip.Sound sound : clip.sounds()) {
            clipSink.f64(sound.tick());
            clipSink.text(sound.effect());
         }

         clipSink.varint(clip.tracks().size());

         for (ClipSource.TrackSource track : clip.tracks()) {
            int bone = rig.indexOf(track.bone());
            if (bone < 0) {
               throw new IllegalArgumentException("a track on " + track.bone() + ", not a bone of the rig");
            }

            clipSink.u16(bone);
            keys(clipSink, track.rotation(), pool);
            keys(clipSink, track.position(), pool);
            keys(clipSink, track.scale(), pool);
         }
      }

      ByteSink expressions = new ByteSink();
      expressions.varint(pool.size());

      for (Node node : pool) {
         node(expressions, node);
      }

      ByteSink body = new ByteSink();
      body.section("NAME", names);
      body.section("BONE", bones);
      body.section("HELP", helpers);
      body.section("SOCK", sockets);
      body.section("HASH", hash);
      body.section("EXPR", expressions);
      body.section("CLIP", clipSink);
      return frame(1195987526, seed, 0L, body);
   }

   private static long skeletonHash(ByteSink... parts) {
      long h = -3750763034362895579L;

      for (ByteSink part : parts) {
         for (byte b : part.toArray()) {
            h ^= b & 255;
            h *= 1099511628211L;
         }
      }

      return h;
   }

   private static void keys(ByteSink out, List<ClipSource.Key> keys, List<Node> pool) {
      out.varint(keys.size());

      for (ClipSource.Key key : keys) {
         out.f64(key.time());
         value(out, key.x(), pool);
         value(out, key.y(), pool);
         value(out, key.z(), pool);
         if (key.easing() == null) {
            out.u8(0);
         } else {
            out.u8(1);
            out.text(key.easing());
         }

         out.varint(key.args().length);

         for (double a : key.args()) {
            out.f64(a);
         }
      }
   }

   private static void value(ByteSink out, Node node, List<Node> pool) {
      if (node instanceof Node.Num num) {
         out.u8(0);
         out.f64(num.value());
      } else {
         out.u8(1);
         out.varint(pool.size());
         pool.add(node);
      }
   }

   private static void node(ByteSink out, Node node) {
      if (node instanceof Node.Num num) {
         out.u8(0);
         out.f64(num.value());
      } else if (node instanceof Node.Name name) {
         out.u8(1);
         out.text(name.name());
      } else if (node instanceof Node.Unary unary) {
         out.u8(2);
         out.u8(unary.op());
         node(out, unary.operand());
      } else if (node instanceof Node.Binary binary) {
         out.u8(3);
         out.u8(binary.op());
         node(out, binary.left());
         node(out, binary.right());
      } else if (node instanceof Node.Ternary ternary) {
         out.u8(4);
         node(out, ternary.condition());
         node(out, ternary.yes());
         node(out, ternary.no());
      } else if (node instanceof Node.Call call) {
         out.u8(5);
         out.text(call.name());
         out.varint(call.args().length);

         for (Node arg : call.args()) {
            node(out, arg);
         }
      } else if (node instanceof Node.Assign assign) {
         out.u8(6);
         out.text(assign.name());
         node(out, assign.value());
      } else {
         Node.Block block = (Node.Block)node;
         out.u8(7);
         out.varint(block.statements().length);

         for (int i = 0; i < block.statements().length; i++) {
            out.u8(block.returns()[i] ? 1 : 0);
            node(out, block.statements()[i]);
         }
      }
   }

   private static Node node(ByteSource in) {
      int kind = in.u8();

      return (Node)(switch (kind) {
         case 0 -> new Node.Num(in.f64());
         case 1 -> new Node.Name(in.text());
         case 2 -> new Node.Unary(in.u8(), node(in));
         case 3 -> {
            int op = in.u8();
            Node left = node(in);
            yield new Node.Binary(op, left, node(in));
         }
         case 4 -> {
            Node condition = node(in);
            Node yes = node(in);
            yield new Node.Ternary(condition, yes, node(in));
         }
         case 5 -> {
            String name = in.text();
            Node[] args = new Node[in.varint()];

            for (int i = 0; i < args.length; i++) {
               args[i] = node(in);
            }

            yield new Node.Call(name, args);
         }
         case 6 -> {
            String name = in.text();
            yield new Node.Assign(name, node(in));
         }
         case 7 -> {
            int n = in.varint();
            Node[] statements = new Node[n];
            boolean[] returns = new boolean[n];

            for (int i = 0; i < n; i++) {
               returns[i] = in.u8() != 0;
               statements[i] = node(in);
            }

            yield new Node.Block(statements, returns);
         }
         default -> throw new IllegalArgumentException("an expression of kind " + kind);
      });
   }

   @Override
   public RigFile.Compiled readRig(byte[] bytes) {
      Map<String, ByteSource> sections = body(bytes, 1195987526, 0L, "rig", "the rig does not open");
      ByteSource names = section(sections, "NAME");
      String[] name = new String[names.varint()];

      for (int i = 0; i < name.length; i++) {
         name[i] = names.text();
      }

      ByteSource boneIn = section(sections, "BONE");
      int count = boneIn.u16();
      if (count != name.length) {
         throw new IllegalArgumentException("the rig's names do not match its bones");
      } else {
         int[] parent = new int[count];
         float[][] values = new float[count][6];
         boolean[] handle = new boolean[count];
         List<List<Integer>> children = new ArrayList<>();

         for (int i = 0; i < count; i++) {
            int p = boneIn.u16();
            parent[i] = p == 65535 ? -1 : p;

            for (int k = 0; k < 6; k++) {
               values[i][k] = boneIn.f32();
            }

            handle[i] = (boneIn.u8() & 1) != 0;
            if (boneIn.u64() != Names.hash(name[i])) {
               throw new IllegalArgumentException("the rig is damaged");
            }

            children.add(new ArrayList<>());
            if (parent[i] >= 0) {
               children.get(parent[i]).add(i);
            }
         }

         List<RigBone> bones = new ArrayList<>(count);

         for (int i = 0; i < count; i++) {
            int[] kids = children.get(i).stream().mapToInt(Integer::intValue).toArray();
            float[] v = values[i];
            bones.add(new RigBone(i, name[i], parent[i], v[0], v[1], v[2], v[3], v[4], v[5], List.of(), kids, handle[i]));
         }

         ByteSource helperIn = section(sections, "HELP");
         List<RigHelper> helpers = new ArrayList<>();
         int i = 0;

         for (int n = helperIn.u16(); i < n; i++) {
            int bone = helperIn.u16();
            int kind = helperIn.u8();
            helpers.add(new RigHelper(bone, kind, helperIn.f32()));
         }

         ByteSource socketIn = section(sections, "SOCK");
         List<RigSocket> sockets = new ArrayList<>();
         int ix = 0;

         for (int n = socketIn.u16(); ix < n; ix++) {
            String socketName = socketIn.text();
            long socketHash = socketIn.u64();
            int bone = socketIn.u16();
            sockets.add(
               new RigSocket(
                  socketName, socketHash, bone, socketIn.f32(), socketIn.f32(), socketIn.f32(), socketIn.f32(), socketIn.f32(), socketIn.f32(), socketIn.f32()
               )
            );
         }

         long hash = section(sections, "HASH").u64();
         ByteSource exprIn = section(sections, "EXPR");
         Node[] pool = new Node[exprIn.varint()];

         for (int ixx = 0; ixx < pool.length; ixx++) {
            pool[ixx] = node(exprIn);
         }

         ByteSource clipIn = section(sections, "CLIP");
         List<ClipSource> clips = new ArrayList<>();
         Clip.Loop[] loops = Clip.Loop.values();
         int c = 0;

         for (int n = clipIn.varint(); c < n; c++) {
            String clipName = clipIn.text();
            double length = clipIn.f64();
            Clip.Loop loop = loops[clipIn.u8()];
            List<Clip.Sound> sounds = new ArrayList<>();
            int s = 0;

            for (int ns = clipIn.varint(); s < ns; s++) {
               double tick = clipIn.f64();
               sounds.add(new Clip.Sound(tick, clipIn.text()));
            }

            List<ClipSource.TrackSource> tracks = new ArrayList<>();
            int t = 0;

            for (int nt = clipIn.varint(); t < nt; t++) {
               String bone = name[clipIn.u16()];
               List<ClipSource.Key> rotation = keys(clipIn, pool);
               List<ClipSource.Key> position = keys(clipIn, pool);
               tracks.add(new ClipSource.TrackSource(bone, rotation, position, keys(clipIn, pool)));
            }

            clips.add(new ClipSource(clipName, length, loop, List.copyOf(tracks), List.copyOf(sounds)));
         }

         Rig rig = Rig.of("", 0, 0, bones, List.of(), helpers, sockets, hash);
         return new RigFile.Compiled(rig, List.copyOf(clips));
      }
   }

   private static List<ClipSource.Key> keys(ByteSource in, Node[] pool) {
      int n = in.varint();
      List<ClipSource.Key> keys = new ArrayList<>(n);

      for (int i = 0; i < n; i++) {
         double time = in.f64();
         Node x = value(in, pool);
         Node y = value(in, pool);
         Node z = value(in, pool);
         String easing = in.u8() == 0 ? null : in.text();
         double[] args = new double[in.varint()];

         for (int a = 0; a < args.length; a++) {
            args[a] = in.f64();
         }

         keys.add(new ClipSource.Key(time, x, y, z, easing, args));
      }

      return List.copyOf(keys);
   }

   private static Node value(ByteSource in, Node[] pool) {
      return (Node)(in.u8() == 0 ? new Node.Num(in.f64()) : pool[in.varint()]);
   }

   @Override
   public byte[] writeModel(ModelTables t, long seed) {
      ByteSink head = new ByteSink();
      head.u64(t.rigHash());
      head.u32(t.mark());
      head.u64(seed);
      head.u16(t.bones());
      head.u16(t.textureWidth());
      head.u16(t.textureHeight());

      for (int i = 0; i < 6; i++) {
         head.f32(t.bounds()[i]);
      }

      head.text(t.id());
      ByteSink materials = new ByteSink();
      materials.u8(t.materials().length);

      for (Model.Material m : t.materials()) {
         materials.u8(m.kind());
         materials.u8(m.textureSlot());
         materials.u8(m.tintSlot());
      }

      ByteSink extents = new ByteSink();
      extents.u16(t.bones());

      for (float f : t.extents()) {
         extents.f32(f);
      }

      ByteSink corners = new ByteSink();
      int n = t.cornerFollow().length;
      corners.varint(n);
      int px = 0;
      int py = 0;
      int pz = 0;

      for (int i = 0; i < n; i++) {
         corners.u16(t.cornerFollow()[i]);
         int x = t.cornerOffset()[i * 3];
         int y = t.cornerOffset()[i * 3 + 1];
         int z = t.cornerOffset()[i * 3 + 2];
         corners.zigzag(x - px);
         corners.zigzag(y - py);
         corners.zigzag(z - pz);
         px = x;
         py = y;
         pz = z;
      }

      ByteSink cubes = new ByteSink();
      int cubeCount = t.range().length;
      cubes.varint(cubeCount);
      int lastU = 0;
      int lastV = 0;

      for (int c = 0; c < cubeCount; c++) {
         for (int k = 0; k < 8; k++) {
            cubes.varint(t.cubeCorner()[c * 8 + k]);
         }

         cubes.u8(t.cubeFlags()[c]);
         cubes.u8(t.faceMask()[c]);
         cubes.u8(t.material()[c]);
         cubes.u8(t.range()[c]);
         cubes.u8(t.subdivision()[c]);
         int mask = t.faceMask()[c] & 255;

         for (int f = 0; f < 6; f++) {
            if ((mask & 1 << f) != 0) {
               for (int k = 0; k < 4; k++) {
                  int u = t.cubeUv()[(c * 6 + f) * 8 + k * 2];
                  int v = t.cubeUv()[(c * 6 + f) * 8 + k * 2 + 1];
                  cubes.zigzag(u - lastU);
                  cubes.zigzag(v - lastV);
                  lastU = u;
                  lastV = v;
               }

               for (int a = 0; a < 3; a++) {
                  cubes.u16(t.cubeNormal()[(c * 6 + f) * 3 + a]);
               }
            }
         }
      }

      ByteSink profiles = new ByteSink();
      profiles.varint(t.profiles().length);

      for (Model.Profile p : t.profiles()) {
         profiles.varint(p.cube());
         profiles.u16(p.anchor() < 0 ? '\uffff' : p.anchor());
         profiles.f32(p.dorsalX());
         profiles.f32(p.dorsalY());
         profiles.f32(p.dorsalZ());
         profiles.u8(p.creasePeak());
         profiles.f32(p.uStart());
         profiles.f32(p.uEnd());
         profiles.u8((p.pinU0() ? 1 : 0) | (p.pinU1() ? 2 : 0) | (p.edgeExtension() ? 4 : 0));
         profiles.f32(p.peakScale());
         if (p.foldRef() == null) {
            profiles.u8(0);
         } else {
            profiles.u8(1);

            for (int k = 0; k < 3; k++) {
               profiles.u16(p.foldRef()[k]);
            }
         }

         profiles.f32(p.restRatio());
         profiles.u32(p.phase());
      }

      ByteSink body = new ByteSink();
      body.section("HEAD", head);
      body.section("MATL", materials);
      body.section("EXTN", extents);
      body.section("CORN", corners);
      body.section("CUBE", cubes);
      body.section("PROF", profiles);
      return frame(1279544646, seed, t.rigHash(), body);
   }

   @Override
   public Model readModel(byte[] bytes, Rig rig) {
      Map<String, ByteSource> sections = body(bytes, 1279544646, rig.hash(), "model", "the model does not open on this rig");
      ByteSource head = section(sections, "HEAD");
      long rigHash = head.u64();
      if (rigHash != rig.hash()) {
         throw new IllegalArgumentException("the model does not open on this rig");
      } else {
         int mark = head.u32();
         long seed = head.u64();
         int bones = head.u16();
         if (bones != rig.size()) {
            throw new IllegalArgumentException("the model was compiled on another skeleton");
         } else {
            int width = head.u16();
            int height = head.u16();
            float[] bounds = new float[6];

            for (int i = 0; i < 6; i++) {
               bounds[i] = head.f32();
            }

            String id = head.text();
            ByteSource materialIn = section(sections, "MATL");
            Model.Material[] materials = new Model.Material[materialIn.u8()];

            for (int i = 0; i < materials.length; i++) {
               materials[i] = new Model.Material(materialIn.u8(), materialIn.u8(), materialIn.u8());
            }

            ByteSource extentIn = section(sections, "EXTN");
            float[] extents = new float[extentIn.u16() * 9];

            for (int i = 0; i < extents.length; i++) {
               extents[i] = extentIn.f32();
            }

            float[] pivots = ModelTables.followPivots(rig);
            ByteSource cornerIn = section(sections, "CORN");
            int n = cornerIn.varint();
            int[] follow = new int[n];
            float[] points = new float[n * 3];
            int px = 0;
            int py = 0;
            int pz = 0;

            for (int i = 0; i < n; i++) {
               int f = cornerIn.u16();
               if (f * 3 + 2 >= pivots.length) {
                  throw new IllegalArgumentException("a corner follows a joint the rig lacks");
               }

               follow[i] = f;
               px += cornerIn.zigzag();
               py += cornerIn.zigzag();
               pz += cornerIn.zigzag();
               points[i * 3] = ModelTables.corner(pivots[f * 3], px);
               points[i * 3 + 1] = ModelTables.corner(pivots[f * 3 + 1], py);
               points[i * 3 + 2] = ModelTables.corner(pivots[f * 3 + 2], pz);
            }

            ByteSource cubeIn = section(sections, "CUBE");
            int cubes = cubeIn.varint();
            int[] cubeCorner = new int[cubes * 8];
            byte[] flags = new byte[cubes];
            byte[] mask = new byte[cubes];
            byte[] material = new byte[cubes];
            byte[] range = new byte[cubes];
            byte[] subdivision = new byte[cubes];
            float[] uv = new float[cubes * 48];
            float[] normal = new float[cubes * 18];
            int lastU = 0;
            int lastV = 0;

            for (int c = 0; c < cubes; c++) {
               for (int k = 0; k < 8; k++) {
                  int corner = cubeIn.varint();
                  if (corner >= n) {
                     throw new IllegalArgumentException("a cube names a corner the model lacks");
                  }

                  cubeCorner[c * 8 + k] = corner;
               }

               flags[c] = (byte)cubeIn.u8();
               mask[c] = (byte)cubeIn.u8();
               material[c] = (byte)cubeIn.u8();
               range[c] = (byte)cubeIn.u8();
               subdivision[c] = (byte)cubeIn.u8();
               int faces = mask[c] & 255;

               for (int f = 0; f < 6; f++) {
                  if ((faces & 1 << f) != 0) {
                     for (int k = 0; k < 4; k++) {
                        lastU += cubeIn.zigzag();
                        lastV += cubeIn.zigzag();
                        uv[(c * 6 + f) * 8 + k * 2] = lastU / 65536.0F;
                        uv[(c * 6 + f) * 8 + k * 2 + 1] = lastV / 65536.0F;
                     }

                     for (int a = 0; a < 3; a++) {
                        normal[(c * 6 + f) * 3 + a] = (short)cubeIn.u16() / 32767.0F;
                     }
                  }
               }
            }

            ByteSource profileIn = section(sections, "PROF");
            Model.Profile[] profiles = new Model.Profile[profileIn.varint()];

            for (int i = 0; i < profiles.length; i++) {
               int cube = profileIn.varint();
               int anchor = profileIn.u16();
               float dx = profileIn.f32();
               float dy = profileIn.f32();
               float dz = profileIn.f32();
               int peak = profileIn.u8();
               float uStart = profileIn.f32();
               float uEnd = profileIn.f32();
               int pins = profileIn.u8();
               float peakScale = profileIn.f32();
               int[] foldRef = null;
               if (profileIn.u8() != 0) {
                  foldRef = new int[]{profileIn.u16(), profileIn.u16(), profileIn.u16()};
               }

               float restRatio = profileIn.f32();
               int phase = profileIn.u32();
               profiles[i] = new Model.Profile(
                  cube,
                  anchor == 65535 ? -1 : anchor,
                  dx,
                  dy,
                  dz,
                  peak,
                  uStart,
                  uEnd,
                  (pins & 1) != 0,
                  (pins & 2) != 0,
                  peakScale,
                  foldRef,
                  restRatio,
                  (pins & 4) != 0,
                  phase
               );
            }

            return new Model(
               id,
               rigHash,
               mark,
               seed,
               bones,
               width,
               height,
               bounds,
               extents,
               follow,
               points,
               cubeCorner,
               flags,
               mask,
               uv,
               normal,
               material,
               range,
               subdivision,
               profiles,
               materials
            );
         }
      }
   }
}
