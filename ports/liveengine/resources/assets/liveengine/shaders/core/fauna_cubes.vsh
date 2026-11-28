#version 150

// A compiled model, instanced: every vertex pulled from the model's tables by gl_VertexID, posed by the
// instance's palette. One draw per range of cubes, for the whole herd.

#define MINECRAFT_LIGHT_POWER   (0.6)
#define MINECRAFT_AMBIENT_LIGHT (0.4)

vec4 minecraft_mix_light(vec3 lightDir0, vec3 lightDir1, vec3 normal, vec4 color) {
    lightDir0 = normalize(lightDir0);
    lightDir1 = normalize(lightDir1);
    float light0 = max(0.0, dot(lightDir0, normal));
    float light1 = max(0.0, dot(lightDir1, normal));
    float lightAccum = min(1.0, (light0 + light1) * MINECRAFT_LIGHT_POWER + MINECRAFT_AMBIENT_LIGHT);
    return vec4(color.rgb * lightAccum, color.a);
}

float fog_distance(mat4 modelViewMat, vec3 pos, int shape) {
    if (shape == 0) {
        return length((modelViewMat * vec4(pos, 1.0)).xyz);
    } else {
        float distXZ = length((modelViewMat * vec4(pos.x, 0.0, pos.z, 1.0)).xyz);
        float distY = length((modelViewMat * vec4(0.0, pos.y, 0.0, 1.0)).xyz);
        return max(distXZ, distY);
    }
}

in vec3 Position;   // never read: the tables hold every vertex

uniform sampler2D Sampler1;   // overlay
uniform sampler2D Sampler2;   // lightmap
uniform sampler2D Sampler3;   // the palette: two header rows an instance, its bone and helper rows, its profile rows

uniform samplerBuffer CornerTable;    // per corner: rest x y z, the joint it follows
uniform isamplerBuffer CubeTable;     // per cube: each face's four corners, then mask, flips, profile, bone
uniform samplerBuffer FaceTable;      // per cube, per face: uv of corners 0 1, uv of 2 3, rest normal
uniform samplerBuffer ProfileTable;   // per membrane: anchor and dorsal; crease peak, u span, pins

uniform mat4 ProjMat;
uniform mat3 IViewRotMat;
uniform int FogShape;
uniform int HeaderBase;       // the row the header block starts at, after every instance's rows
uniform int Range;            // 0 rigid, 1 stretched, 2 subdivided, 3 membrane
uniform int CubeBase;         // the range's first cube
uniform int RangeVertices;    // vertices of one body in this range, so the body is read off gl_VertexID

uniform vec3 Light0_Direction;
uniform vec3 Light1_Direction;

out float vertexDistance;
out vec4 vertexColor;
out vec4 lightMapColor;
out vec4 overlayColor;
out vec2 texCoord0;
out vec4 normal;
flat out float layer;

const int TRI[6] = int[6](0, 1, 2, 2, 3, 0);
const int GRID = 2;
const int MEMBRANE_U = 3;
const int MEMBRANE_V = 2;

int jointBase;

mat4 poseAt(int row) {
    return mat4(texelFetch(Sampler3, ivec2(0, row), 0), texelFetch(Sampler3, ivec2(1, row), 0),
                texelFetch(Sampler3, ivec2(2, row), 0), texelFetch(Sampler3, ivec2(3, row), 0));
}

mat3 normalAt(int row) {
    return mat3(texelFetch(Sampler3, ivec2(4, row), 0).xyz, texelFetch(Sampler3, ivec2(5, row), 0).xyz,
                texelFetch(Sampler3, ivec2(6, row), 0).xyz);
}

vec3 posed(int corner) {
    vec4 c = texelFetch(CornerTable, corner);
    return (poseAt(jointBase + int(c.w)) * vec4(c.xyz, 1.0)).xyz;
}

vec2 uvAt(int cube, int face, int k) {
    vec4 t = texelFetch(FaceTable, cube * 18 + face * 3 + k / 2);
    return (k & 1) == 0 ? t.xy : t.zw;
}

vec2 bilinear(vec2 a, vec2 b, vec2 c, vec2 d, float u, float v) {
    return a * (1.0 - u) * (1.0 - v) + b * u * (1.0 - v) + c * u * v + d * (1.0 - u) * v;
}

vec3 bilinear3(vec3 a, vec3 b, vec3 c, vec3 d, float u, float v) {
    return a * (1.0 - u) * (1.0 - v) + b * u * (1.0 - v) + c * u * v + d * (1.0 - u) * v;
}

void discardVertex() {
    gl_Position = vec4(2.0, 2.0, 2.0, 1.0);
    vertexDistance = 0.0;
    vertexColor = vec4(0.0);
    lightMapColor = vec4(0.0);
    overlayColor = vec4(0.0);
    texCoord0 = vec2(0.0);
    normal = vec4(0.0);
}

// A point of a membrane panel as drawn: the corners' plane with the crease's billow.
vec3 membraneAt(vec3 p1, vec3 p2, vec3 p3, vec3 p4, vec3 dorsal, float height, vec4 pb, int flags, float u, float v) {
    float uSpan = pb.y + (pb.z - pb.y) * u;
    float taper = (int(pb.x) == 1 ? uSpan : 1.0 - uSpan);
    taper *= ((flags & 1) != 0 ? u : 1.0) * ((flags & 2) != 0 ? 1.0 - u : 1.0);
    float shape = (1.0 - abs(2.0 * v - 1.0)) * taper;
    return bilinear3(p1, p2, p3, p4, u, v) + dorsal * (-height * shape);
}

void main() {
    // The body and the vertex within it both come off gl_VertexID: this stage has no attribute to read,
    // and an attributeless instanced draw does not hand every driver a sound gl_InstanceID.
    int body = gl_VertexID / RangeVertices;
    int vertex = gl_VertexID - body * RangeVertices;
    int h = HeaderBase + body * 2;
    mat4 modelView = mat4(
        texelFetch(Sampler3, ivec2(0, h), 0),
        texelFetch(Sampler3, ivec2(1, h), 0),
        texelFetch(Sampler3, ivec2(2, h), 0),
        texelFetch(Sampler3, ivec2(3, h), 0));
    mat3 rootNormal = mat3(
        texelFetch(Sampler3, ivec2(4, h), 0).xyz,
        texelFetch(Sampler3, ivec2(5, h), 0).xyz,
        texelFetch(Sampler3, ivec2(6, h), 0).xyz);
    vec4 coords = texelFetch(Sampler3, ivec2(7, h), 0);
    vec4 color = texelFetch(Sampler3, ivec2(0, h + 1), 0);
    vec4 where = texelFetch(Sampler3, ivec2(1, h + 1), 0);
    jointBase = int(where.y);
    int profileBase = int(where.z);
    layer = where.x;

    int perCube = Range == 2 ? 6 * GRID * GRID * 6 : Range == 3 ? 2 * MEMBRANE_U * MEMBRANE_V * 6 : 36;
    int cube = CubeBase + vertex / perCube;
    int r = vertex % perCube;
    ivec4 info = texelFetch(CubeTable, cube * 7 + 6);

    vec3 modelPos;
    vec3 n;
    vec2 uv;

    if (Range == 3) {
        // A membrane: both sides on the grid, the side the camera does not see collapsed, as the mesher draws it.
        int side = r / (MEMBRANE_U * MEMBRANE_V * 6);
        int s = r % (MEMBRANE_U * MEMBRANE_V * 6);
        int cell = s / 6;
        int q = TRI[s % 6];
        int ci = cell % MEMBRANE_U, cj = cell / MEMBRANE_U;
        // The top side runs (i,j) (i+1,j) (i+1,j+1) (i,j+1); the other side the reverse.
        int di = q == 1 || q == 2 ? 1 : 0;
        int dj = side == 0 ? (q >= 2 ? 1 : 0) : (q >= 2 ? 0 : 1);
        float u = float(ci + di) / float(MEMBRANE_U);
        float v = float(cj + dj) / float(MEMBRANE_V);

        ivec4 fc = texelFetch(CubeTable, cube * 7 + 4);
        vec3 p1 = posed(fc.x), p2 = posed(fc.y), p3 = posed(fc.z), p4 = posed(fc.w);
        vec4 pa = texelFetch(ProfileTable, info.z * 2);
        vec4 pb = texelFetch(ProfileTable, info.z * 2 + 1);
        int flags = int(pb.w);
        if ((flags & 4) != 0) {
            vec3 e1 = p1 - p2;
            if (dot(e1, e1) > 1e-9) p1 += normalize(e1) * (1.5 / 16.0);
            vec3 e4 = p4 - p3;
            if (dot(e4, e4) > 1e-9) p4 += normalize(e4) * (1.5 / 16.0);
        }
        vec3 dorsal = vec3(0.0);
        if (pa.x >= 0.0) dorsal = mat3(poseAt(jointBase + int(pa.x))) * pa.yzw;
        if (dot(dorsal, dorsal) <= 1e-9) dorsal = cross(p2 - p1, p4 - p1);
        dorsal = dot(dorsal, dorsal) > 1e-9 ? normalize(dorsal) : vec3(0.0, 1.0, 0.0);

        int p = info.z;
        float height = texelFetch(Sampler3, ivec2((p / 4) % 8, profileBase + p / 32), 0)[p % 4];

        // Each cell shows the side the camera faces on the billowed surface, not on the corners' flat plane.
        float u0 = float(ci) / float(MEMBRANE_U), u1 = float(ci + 1) / float(MEMBRANE_U);
        float v0 = float(cj) / float(MEMBRANE_V), v1 = float(cj + 1) / float(MEMBRANE_V);
        vec3 c00 = membraneAt(p1, p2, p3, p4, dorsal, height, pb, flags, u0, v0);
        vec3 c10 = membraneAt(p1, p2, p3, p4, dorsal, height, pb, flags, u1, v0);
        vec3 c11 = membraneAt(p1, p2, p3, p4, dorsal, height, pb, flags, u1, v1);
        vec3 c01 = membraneAt(p1, p2, p3, p4, dorsal, height, pb, flags, u0, v1);
        vec3 cellUp = cross(c11 - c00, c01 - c10);
        if (dot(cellUp, dorsal) < 0.0) cellUp = -cellUp;
        if (dot(cellUp, cellUp) <= 1e-12) cellUp = dorsal;
        vec3 centre = (modelView * vec4((c00 + c10 + c11 + c01) * 0.25, 1.0)).xyz;
        bool top = dot(mat3(modelView) * cellUp, centre) < 0.0;
        if (top != (side == 0)) {
            discardVertex();
            return;
        }
        modelPos = membraneAt(p1, p2, p3, p4, dorsal, height, pb, flags, u, v);
        n = rootNormal * (side == 0 ? dorsal : -dorsal);
        int uvFace = side == 0 ? 4 : 5;
        uv = bilinear(uvAt(cube, uvFace, 0), uvAt(cube, uvFace, 1), uvAt(cube, uvFace, 2), uvAt(cube, uvFace, 3), u, v);
    } else if (Range == 2) {
        // A subdivided face: each cell bilinear between the face's four posed corners.
        int face = r / (GRID * GRID * 6);
        int s = r % (GRID * GRID * 6);
        if ((info.x & (1 << face)) == 0) {
            discardVertex();
            return;
        }
        int cell = s / 6;
        int q = TRI[s % 6];
        int ci = cell % GRID, cj = cell / GRID;
        float u0 = float(ci) / float(GRID), u1 = float(ci + 1) / float(GRID);
        float v0 = float(cj) / float(GRID), v1 = float(cj + 1) / float(GRID);
        ivec4 fc = texelFetch(CubeTable, cube * 7 + face);
        vec3 a = posed(fc.x), b = posed(fc.y), c = posed(fc.z), d = posed(fc.w);
        vec3 c00 = bilinear3(a, b, c, d, u0, v0), c10 = bilinear3(a, b, c, d, u1, v0);
        vec3 c11 = bilinear3(a, b, c, d, u1, v1), c01 = bilinear3(a, b, c, d, u0, v1);
        float u = q == 1 || q == 2 ? u1 : u0;
        float v = q >= 2 ? v1 : v0;
        modelPos = bilinear3(a, b, c, d, u, v);
        n = rootNormal * normalize(cross(c11 - c00, c01 - c10));
        uv = bilinear(uvAt(cube, face, 0), uvAt(cube, face, 1), uvAt(cube, face, 2), uvAt(cube, face, 3), u, v);
    } else {
        int face = r / 6;
        int k = TRI[r % 6];
        if ((info.x & (1 << face)) == 0) {
            discardVertex();
            return;
        }
        ivec4 fc = texelFetch(CubeTable, cube * 7 + face);
        modelPos = posed(fc[k]);
        if (Range == 0) {
            // A rigid cube: its bone's normal matrix on the face's rest normal, as the cube mesh draws it.
            vec3 rest = texelFetch(FaceTable, cube * 18 + face * 3 + 2).xyz;
            n = rootNormal * (normalAt(jointBase + info.w) * rest);
            if (n.x < 0.0 && (info.y & 1) != 0) n.x = -n.x;
            if (n.y < 0.0 && (info.y & 2) != 0) n.y = -n.y;
            if (n.z < 0.0 && (info.y & 4) != 0) n.z = -n.z;
        } else {
            vec3 a = posed(fc.x), b = posed(fc.y), c = posed(fc.z), d = posed(fc.w);
            n = rootNormal * normalize(cross(c - a, d - b));
        }
        uv = uvAt(cube, face, k);
    }

    gl_Position = ProjMat * modelView * vec4(modelPos, 1.0);
    vertexDistance = fog_distance(modelView, IViewRotMat * modelPos, FogShape);
    vertexColor = minecraft_mix_light(Light0_Direction, Light1_Direction, n, color);
    lightMapColor = texelFetch(Sampler2, ivec2(coords.xy) / 16, 0);
    overlayColor = texelFetch(Sampler1, ivec2(coords.zw), 0);
    texCoord0 = uv;
    normal = ProjMat * modelView * vec4(n, 0.0);
}
