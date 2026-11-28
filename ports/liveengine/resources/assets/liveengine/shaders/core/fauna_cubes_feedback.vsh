#version 150

// A compiled model skinned for a shader pack or any render type: four vertices a quad, pulled from the model's
// tables by gl_VertexID and written by transform feedback in the entity vertex layout.

uniform sampler2D Sampler3;           // the palette: the body's bone rows, then its helper rows, then profile rows
uniform samplerBuffer CornerTable;
uniform isamplerBuffer CubeTable;
uniform samplerBuffer FaceTable;
uniform samplerBuffer ProfileTable;

uniform mat4 RootPose;        // the pose stack at the model root: model space -> the draw's space
uniform mat3 RootNormal;
uniform vec4 VertexColor;
uniform ivec2 LightUV;
uniform ivec2 OverlayUV;
uniform ivec3 EntityInfo;
uniform int ProfileRow;
uniform int Range;
uniform int CubeBase;

out vec3 outPosition;
out vec4 outColor;
out vec2 outUV0;
flat out ivec2 outUV1;
flat out ivec2 outUV2;
out vec3 outNormal;
flat out ivec3 outEntity;
out vec2 outMidTex;
out vec4 outTangent;

const int GRID = 2;
const int MEMBRANE_U = 3;
const int MEMBRANE_V = 2;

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
    return (RootPose * (poseAt(int(c.w)) * vec4(c.xyz, 1.0))).xyz;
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

// IrisQuad's tangent: the direction U grows across the quad, square to the normal, with its handedness.
vec4 tangentOf(vec3 q0, vec3 q1, vec3 q2, vec3 q3, vec2 t0, vec2 t1, vec2 t2, vec2 t3, vec3 n) {
    float area1 = (t1.x - t0.x) * (t2.y - t0.y) - (t2.x - t0.x) * (t1.y - t0.y);
    float area2 = (t2.x - t0.x) * (t3.y - t0.y) - (t3.x - t0.x) * (t2.y - t0.y);
    bool first = abs(area1) >= abs(area2);
    vec3 e1 = (first ? q1 : q2) - q0;
    vec3 e2 = (first ? q2 : q3) - q0;
    vec2 d1 = (first ? t1 : t2) - t0;
    vec2 d2 = (first ? t2 : t3) - t0;
    float area = first ? area1 : area2;
    vec3 t = e1;
    float w = 1.0;
    if (area != 0.0) {
        t = (d2.y * e1 - d1.y * e2) / area;
        vec3 b = (d1.x * e2 - d2.x * e1) / area;
        w = dot(cross(t, n), b) < 0.0 ? -1.0 : 1.0;
    }
    t -= n * dot(t, n);
    float len = length(t);
    if (len > 0.0) t /= len;
    return vec4(t, w);
}

void main() {
    int perCube = Range == 2 ? 6 * GRID * GRID * 4 : Range == 3 ? 2 * MEMBRANE_U * MEMBRANE_V * 4 : 24;
    int cube = CubeBase + gl_VertexID / perCube;
    int r = gl_VertexID % perCube;
    int q = r % 4;
    ivec4 info = texelFetch(CubeTable, cube * 7 + 6);

    vec3 c0, c1, c2, c3;
    vec2 t0, t1, t2, t3;
    vec3 n;
    bool hidden = false;

    if (Range == 3) {
        int side = r / (MEMBRANE_U * MEMBRANE_V * 4);
        int cell = (r % (MEMBRANE_U * MEMBRANE_V * 4)) / 4;
        int ci = cell % MEMBRANE_U, cj = cell / MEMBRANE_U;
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
        if (pa.x >= 0.0) dorsal = mat3(RootPose) * (mat3(poseAt(int(pa.x))) * pa.yzw);
        if (dot(dorsal, dorsal) <= 1e-9) dorsal = cross(p2 - p1, p4 - p1);
        dorsal = dot(dorsal, dorsal) > 1e-9 ? normalize(dorsal) : vec3(0.0, 1.0, 0.0);

        int p = info.z;
        float height = texelFetch(Sampler3, ivec2((p / 4) % 8, ProfileRow + p / 32), 0)[p % 4];
        // The root's scale on the crease, as the corners carry it.
        height *= length(mat3(RootPose) * vec3(0.0, 1.0, 0.0));
        int uvFace = side == 0 ? 4 : 5;
        vec2 a = uvAt(cube, uvFace, 0), b = uvAt(cube, uvFace, 1), c = uvAt(cube, uvFace, 2), d = uvAt(cube, uvFace, 3);
        vec3 corner[4];
        vec2 tex[4];
        for (int k = 0; k < 4; k++) {
            int di = k == 1 || k == 2 ? 1 : 0;
            int dj = side == 0 ? (k >= 2 ? 1 : 0) : (k >= 2 ? 0 : 1);
            float u = float(ci + di) / float(MEMBRANE_U);
            float v = float(cj + dj) / float(MEMBRANE_V);
            float uSpan = pb.y + (pb.z - pb.y) * u;
            float taper = (int(pb.x) == 1 ? uSpan : 1.0 - uSpan);
            taper *= ((flags & 1) != 0 ? u : 1.0) * ((flags & 2) != 0 ? 1.0 - u : 1.0);
            float shape = (1.0 - abs(2.0 * v - 1.0)) * taper;
            corner[k] = bilinear3(p1, p2, p3, p4, u, v) + dorsal * (-height * shape);
            tex[k] = bilinear(a, b, c, d, u, v);
        }
        // Each cell shows the side the camera faces on the billowed surface, not on the corners' flat plane.
        vec3 cellUp = cross(corner[2] - corner[0], corner[3] - corner[1]);
        if (dot(cellUp, dorsal) < 0.0) cellUp = -cellUp;
        if (dot(cellUp, cellUp) <= 1e-12) cellUp = dorsal;
        bool top = dot(cellUp, (corner[0] + corner[1] + corner[2] + corner[3]) * 0.25) < 0.0;
        hidden = top != (side == 0);
        c0 = corner[0]; c1 = corner[1]; c2 = corner[2]; c3 = corner[3];
        t0 = tex[0]; t1 = tex[1]; t2 = tex[2]; t3 = tex[3];
        n = side == 0 ? dorsal : -dorsal;
        // A pack turns the normal of a back face around: a mirrored wing's panel winds its quad toward its normal.
        if (dot(cross(c2 - c0, c3 - c1), n) < 0.0) {
            vec3 cs = c1; c1 = c3; c3 = cs;
            vec2 ts = t1; t1 = t3; t3 = ts;
        }
    } else if (Range == 2) {
        int face = r / (GRID * GRID * 4);
        int cell = (r % (GRID * GRID * 4)) / 4;
        hidden = (info.x & (1 << face)) == 0;
        int ci = cell % GRID, cj = cell / GRID;
        float u0 = float(ci) / float(GRID), u1 = float(ci + 1) / float(GRID);
        float v0 = float(cj) / float(GRID), v1 = float(cj + 1) / float(GRID);
        ivec4 fc = texelFetch(CubeTable, cube * 7 + face);
        vec3 a = posed(fc.x), b = posed(fc.y), c = posed(fc.z), d = posed(fc.w);
        c0 = bilinear3(a, b, c, d, u0, v0);
        c1 = bilinear3(a, b, c, d, u1, v0);
        c2 = bilinear3(a, b, c, d, u1, v1);
        c3 = bilinear3(a, b, c, d, u0, v1);
        vec2 ua = uvAt(cube, face, 0), ub = uvAt(cube, face, 1), uc = uvAt(cube, face, 2), ud = uvAt(cube, face, 3);
        t0 = bilinear(ua, ub, uc, ud, u0, v0);
        t1 = bilinear(ua, ub, uc, ud, u1, v0);
        t2 = bilinear(ua, ub, uc, ud, u1, v1);
        t3 = bilinear(ua, ub, uc, ud, u0, v1);
        n = normalize(cross(c2 - c0, c3 - c1));
    } else {
        int face = r / 4;
        hidden = (info.x & (1 << face)) == 0;
        ivec4 fc = texelFetch(CubeTable, cube * 7 + face);
        c0 = posed(fc.x); c1 = posed(fc.y); c2 = posed(fc.z); c3 = posed(fc.w);
        t0 = uvAt(cube, face, 0); t1 = uvAt(cube, face, 1); t2 = uvAt(cube, face, 2); t3 = uvAt(cube, face, 3);
        n = normalize(cross(c2 - c0, c3 - c1));
    }

    vec3 position = q == 0 ? c0 : q == 1 ? c1 : q == 2 ? c2 : c3;
    vec2 uv = q == 0 ? t0 : q == 1 ? t1 : q == 2 ? t2 : t3;
    if (hidden) {
        // A face not drawn folds to one point: a quad with no area.
        position = c0;
    }
    n = dot(n, n) > 0.0 ? normalize(n) : vec3(0.0, 1.0, 0.0);
    outPosition = position;
    outNormal = trunc(n * 127.0) / 127.0;
    vec4 t = tangentOf(c0, c1, c2, c3, t0, t1, t2, t3, n);
    outTangent = vec4(trunc(t.xyz * 127.0), trunc(t.w * 127.0));
    outColor = trunc(VertexColor * 255.0) / 255.0;
    outUV0 = uv;
    outUV1 = OverlayUV;
    outUV2 = LightUV;
    outEntity = EntityInfo;
    outMidTex = (t0 + t1 + t2 + t3) * 0.25;
    gl_Position = vec4(0.0, 0.0, 0.0, 1.0);
}
