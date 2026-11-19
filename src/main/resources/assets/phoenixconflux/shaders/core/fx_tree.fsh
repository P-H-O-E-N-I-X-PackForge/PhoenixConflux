#version 150

// The Panoptic tree, as a tree of light. It grows from a sapling to a giant as the engine feeds it, takes the colours of
// its discipline, and is grown from the engine's own seed, so no two are alike.
//   - a trunk that leans a little, flared at the foot, with limbs going out and up from it and smaller limbs from those.
//     Bark is dark and shaded from above, and veins of light run up it, with pulses climbing through them
//   - a crown of foliage, a glowing cloud of leaves eaten into clumps by noise, with sparks of bright leaf in it
//   - leaves falling from it as it matures, light shafts through it, and glowing roots in a ring on the ground
// The trunk and limbs are found in closed form, nearest first, so branches hide one another. The crown is made of
// clumps of leaves, one on the end of each small limb, marched front to back so leaves hide what is behind them, and only
// for rays through its bounding sphere. The output is premultiplied, so the tree is solid where it is solid. The units are blocks; the bottom of the tree is 26 blocks below the middle of
// the box.

uniform float Time;
uniform float Power;
uniform float Seed;
uniform float Scale;
uniform float Detail;   // 0.3 to 1, how many steps the march takes
uniform vec3 Centre;
uniform vec3 ColorA;    // the leaves
uniform vec3 ColorB;    // the bright leaves
uniform vec3 Trunk;     // the bark
uniform vec3 Glow;      // the light of the veins and the roots
uniform vec4 P0;        // x how grown it is 0..1, y its height in blocks, z the radius of its trunk, w how dense its leaves are
uniform vec4 P1;        // x how strongly it glows 0..1, y how fast leaves fall

in vec3 wpos;
out vec4 fragColor;

const vec3 HALF = vec3(30.0, 28.0, 30.0);
const float BASE = -26.0;       // the ground, in the box's own coordinates
const float TAU = 6.2831853;

float h11(float p) {
    p = fract(p * 0.1031);
    p *= p + 33.33;
    p *= p + p;
    return fract(p);
}

float h31(vec3 p) {
    p = fract(p * 0.1031);
    p += dot(p, p.yzx + 33.33);
    return fract((p.x + p.y) * p.z);
}

float n3(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(h31(i), h31(i + vec3(1.0, 0.0, 0.0)), f.x),
                   mix(h31(i + vec3(0.0, 1.0, 0.0)), h31(i + vec3(1.0, 1.0, 0.0)), f.x), f.y),
               mix(mix(h31(i + vec3(0.0, 0.0, 1.0)), h31(i + vec3(1.0, 0.0, 1.0)), f.x),
                   mix(h31(i + vec3(0.0, 1.0, 1.0)), h31(i + vec3(1.0, 1.0, 1.0)), f.x), f.y), f.z);
}

vec2 boxHit(vec3 ro, vec3 rd, vec3 h) {
    vec3 inv = 1.0 / rd;
    vec3 t0 = (-h - ro) * inv;
    vec3 t1 = (h - ro) * inv;
    vec3 tmin = min(t0, t1);
    vec3 tmax = max(t0, t1);
    return vec2(max(max(tmin.x, tmin.y), tmin.z), min(min(tmax.x, tmax.y), tmax.z));
}

vec2 sphereSeg(vec3 ro, vec3 rd, vec3 c, float R) {
    vec3 oc = ro - c;
    float b = dot(oc, rd);
    float h = b * b - (dot(oc, oc) - R * R);
    if (h < 0.0) return vec2(1.0, 0.0);
    float s = sqrt(h);
    return vec2(-b - s, -b + s);
}

// the nearest hit of a ray with a capsule from pa to pb of radius ra, or -1
float iCapsule(vec3 ro, vec3 rd, vec3 pa, vec3 pb, float ra) {
    vec3 ba = pb - pa;
    vec3 oa = ro - pa;
    float baba = dot(ba, ba);
    float bard = dot(ba, rd);
    float baoa = dot(ba, oa);
    float rdoa = dot(rd, oa);
    float oaoa = dot(oa, oa);
    float a = baba - bard * bard;
    float b = baba * rdoa - baoa * bard;
    float c = baba * oaoa - baoa * baoa - ra * ra * baba;
    float h = b * b - a * c;
    if (h >= 0.0) {
        float t = (-b - sqrt(h)) / a;
        float y = baoa + t * bard;
        if (y > 0.0 && y < baba) return t;
        vec3 oc = (y <= 0.0) ? oa : ro - pb;
        b = dot(rd, oc);
        c = dot(oc, oc) - ra * ra;
        h = b * b - c;
        if (h > 0.0) return -b - sqrt(h);
    }
    return -1.0;
}

float pointGlow(vec3 ro, vec3 rd, vec3 pos, float size, float t0, float t1) {
    vec3 v = pos - ro;
    float s = dot(v, rd);
    if (s < t0 - 1.0 || s > t1 + 1.0) return 0.0;
    float d2 = dot(v, v) - s * s;
    return exp(-d2 / (size * size));
}

uniform sampler2D DepthSampler;   // the depth of everything drawn so far, so rays stop at the first block in the way
uniform mat4 ProjMat;
uniform mat4 ModelViewMat;

// how far along the ray (in blocks) the nearest thing already drawn is, or a huge number if there is nothing
float sceneDistance(vec3 rayWorld) {
    float d = texelFetch(DepthSampler, ivec2(gl_FragCoord.xy), 0).r;
    if (d >= 0.99999) return 1.0e9;
    float zn = d * 2.0 - 1.0;
    float zv = -ProjMat[3][2] / (zn + ProjMat[2][2]);       // how far in front of the camera, negative
    vec3 rv = mat3(ModelViewMat) * rayWorld;
    return rv.z < -1.0e-4 ? zv / rv.z : 1.0e9;
}

void main() {
    float k = max(Scale, 0.001);
    vec3 rd = normalize(wpos);
    vec3 ro = -Centre / k;
    float tw = length(wpos) / k;
    vec2 hit = boxHit(ro, rd, HALF);
    if (hit.y <= 0.0 || hit.x >= hit.y) discard;
    float face = hit.x > 0.0 ? hit.x : hit.y;
    if (abs(tw - face) > 0.1) discard;

    float e = P0.x;
    float H = max(P0.y, 2.0);
    float r0 = max(P0.z, 0.2);
    float leafy = P0.w;
    float glow = P1.x;
    float t0 = max(hit.x, 0.0);
    float t1 = min(hit.y, sceneDistance(rd) / k);
    if (t1 <= t0) discard;
    float jit = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453);
    vec3 col = vec3(0.0);
    float T = 1.0;                  // how much of what is behind still shows through
    vec3 ground = vec3(0.0, BASE, 0.0);

    // ---- the shape of the tree, worked out once: the trunk, the limbs, and where the clumps of leaves are ------------
    vec3 trunkA = ground - vec3(0.0, r0 * 0.5, 0.0);
    vec3 trunkB = ground + vec3((h11(Seed + 1.0) - 0.5) * 0.06 * H, 0.5 * H, (h11(Seed + 2.0) - 0.5) * 0.06 * H);
    vec2 treeSeg = sphereSeg(ro, rd, vec3(0.0, BASE + 0.5 * H, 0.0), 0.72 * H + 4.0);
    bool nearTree = treeSeg.x < treeSeg.y;
    int limbs = nearTree ? int(2.0 + 7.0 * e + 0.5) : 0;
    vec3 limbA[9];
    vec3 limbB[9];
    float limbR[9];
    vec3 tips[18];
    vec3 subA[18];
    vec3 subB[18];
    int nTips = 0;
    for (int i = 0; i < 9; i++) {
        if (i >= limbs) break;
        float fi = float(i);
        float u = 0.38 + 0.52 * fract(fi * 0.381966 + h11(Seed + fi) * 0.15);
        vec3 pa = mix(trunkA, trunkB, u);
        float ang = TAU * fract(fi * 0.618034 + h11(Seed + 7.0));
        float reach = H * (0.2 + 0.18 * h11(Seed + fi * 3.0 + 1.0));
        float gain = H * (0.16 + 0.2 * h11(Seed + fi * 3.0 + 2.0));
        vec3 pb = pa + vec3(cos(ang) * reach, gain, sin(ang) * reach);
        limbA[i] = pa;
        limbB[i] = pb;
        limbR[i] = r0 * (0.5 - 0.25 * u);
        for (int j = 0; j < 2; j++) {
            float sgn = j == 0 ? 1.0 : -1.0;
            vec3 qa = mix(pa, pb, 0.55);
            vec3 qb = qa + vec3(cos(ang + sgn * 0.8) * reach * 0.55, gain * 0.5, sin(ang + sgn * 0.8) * reach * 0.55);
            subA[nTips] = qa;
            subB[nTips] = qb;
            tips[nTips] = qb + vec3(0.0, 0.05 * H, 0.0);
            nTips++;
        }
    }

    // ---- the trunk and the limbs, nearest first -----------------------------------------------------------------------
    float bestT = 1e9;
    vec3 bestA = vec3(0.0);
    vec3 bestB = vec3(0.0);
    {
        float t = nearTree ? iCapsule(ro, rd, trunkA, trunkB, r0 * 0.78) : -1.0;
        if (t > t0 - 1.0 && t < min(bestT, t1)) { bestT = t; bestA = trunkA; bestB = trunkB; }
        t = nearTree ? iCapsule(ro, rd, ground, ground + vec3(0.0, r0 * 1.2, 0.0), r0 * 1.25) : -1.0;
        if (t > t0 - 1.0 && t < min(bestT, t1)) { bestT = t; bestA = ground; bestB = ground + vec3(0.0, r0 * 1.2, 0.0); }
        for (int i = 0; i < 9; i++) {
            if (i >= limbs) break;
            t = iCapsule(ro, rd, limbA[i], limbB[i], limbR[i]);
            if (t > t0 - 1.0 && t < min(bestT, t1)) { bestT = t; bestA = limbA[i]; bestB = limbB[i]; }
            for (int j = 0; j < 2; j++) {
                t = iCapsule(ro, rd, subA[2 * i + j], subB[2 * i + j], limbR[i] * 0.55);
                if (t > t0 - 1.0 && t < min(bestT, t1)) { bestT = t; bestA = subA[2 * i + j]; bestB = subB[2 * i + j]; }
            }
        }
    }

    // ---- the crown, marched front to back, as far as the first bit of bark ----------------------------------------------
    vec3 crownC = vec3(0.0, BASE + 0.72 * H, 0.0);
    float crownR = 0.62 * H + 1.0;
    float rc = 0.115 * H + 1.0;                 // how big each clump of leaves is
    {
        vec2 sg = sphereSeg(ro, rd, crownC, crownR);
        if (sg.x < sg.y) {
            float s0 = max(sg.x, t0);
            float s1 = min(sg.y, min(t1, bestT));
            if (s1 > s0 && nTips > 0) {
                int steps = max(8, int(24.0 * Detail));
                float dt = (s1 - s0) / float(steps);
                int act[18];
                int nAct = 0;
                for (int c = 0; c < 18; c++) {
                    if (c >= nTips) break;
                    vec3 v = tips[c] - ro;
                    float sp = dot(v, rd);
                    if (dot(v, v) - sp * sp < 7.0 * rc * rc) {
                        act[nAct] = c;
                        nAct++;
                    }
                }
                float lump = 3.0 / (0.25 * H + 1.0);
                float absorb = 2.2 / (0.1 * H + 1.0);
                for (int i = 0; i < 24; i++) {
                    if (i >= steps || T < 0.03) break;
                    vec3 p = ro + rd * (s0 + (float(i) + jit) * dt);
                    // how much of a clump this is in: a sum over the clumps, so they run into one another
                    float f = 0.0;
                    for (int c = 0; c < 18; c++) {
                        if (c >= nAct) break;
                        vec3 d = p - tips[act[c]];
                        f += exp(-dot(d, d) / (rc * rc));
                    }
                    vec3 dc = p - crownC;
                    f += 0.7 * exp(-dot(dc, dc) / (rc * rc * 5.0));
                    float n = n3(p * lump + vec3(0.0, Time * 0.05, Seed));
                    float n2 = n3(p * lump * 2.7 + 5.0);
                    float dens = smoothstep(0.42, 0.8, f + (n - 0.5) * 0.7) * (0.8 + 0.2 * step(0.35, n2)) * leafy;
                    if (dens > 0.002) {
                        float top = clamp((p.y - (BASE + 0.4 * H)) / (0.62 * H), 0.0, 1.0);
                        float inner = smoothstep(0.9, 2.2, f);
                        vec3 leaf = mix(ColorA, ColorB, clamp(n2 * 0.8 + 0.5 * top, 0.0, 1.0));
                        vec3 cell = floor(p * (1.2 / (0.03 * H + 0.4)));
                        float spark = step(0.93, h31(cell + Seed)) * (0.5 + 0.5 * sin(Time * 2.0 + h31(cell) * 20.0));
                        // lit from above, darker inside the clumps, bright at their edges, with a glow in the middle
                        vec3 c = leaf * (0.3 + 0.9 * top - 0.3 * inner) * (0.8 + 0.4 * n2) + ColorB * spark * 0.9 + Glow * inner * 0.2 * glow;
                        float a = 1.0 - exp(-dens * dt * absorb);
                        col += T * a * c;
                        T *= 1.0 - a;
                    }
                }
            }
        }
    }

    // ---- the bark, opaque, behind whatever leaves are in front of it ---------------------------------------------------
    if (bestT < 1e8) {
        vec3 p = ro + rd * bestT;
        vec3 ba = bestB - bestA;
        float along = clamp(dot(p - bestA, ba) / dot(ba, ba), 0.0, 1.0);
        vec3 nrm = normalize(p - (bestA + ba * along));
        float diff = 0.3 + 0.7 * max(dot(nrm, normalize(vec3(0.3, 0.9, 0.2))), 0.0);
        float rim = pow(1.0 - abs(dot(nrm, rd)), 3.0);
        float rough = n3(p * (3.0 / (0.04 * H + 0.5)) + Seed);
        float vein = pow(n3(p * (1.4 / (0.05 * H + 0.5)) + vec3(Seed, 0.0, 0.0)), 5.0);
        float pulse = 0.35 + 0.65 * pow(0.5 + 0.5 * sin((p.y - BASE) * (6.0 / H) - Time * 1.8 + Seed), 6.0);
        vec3 bark = Trunk * diff * (0.55 + 0.7 * rough) + Glow * (vein * pulse * 1.5 + rim * 0.25) * glow + Glow * 0.1 * glow;
        col += T * bark;
        T = 0.0;
    }
    float alpha = 1.0 - T;

    // ---- things that only add light: the ground, falling leaves, and shafts through the crown -------------------------
    if (abs(rd.y) > 0.001) {
        float tp = (BASE - ro.y) / rd.y;
        if (tp > t0 && tp < t1) {
            vec3 p = ro + rd * tp;
            float r = length(p.xz);
            float ang = atan(p.z, p.x);
            float span = 0.34 * H + 1.0;
            if (r < span * 1.3) {
                float roots = pow(n3(vec3(cos(ang) * 3.0 + Seed, sin(ang) * 3.0, r * 0.35 / (0.1 * H + 0.5))), 6.0) * smoothstep(span, 0.0, r);
                float ring = exp(-pow((r - span * 0.55) / (0.02 * H + 0.15), 2.0)) + exp(-pow((r - span * 0.8) / (0.012 * H + 0.1), 2.0)) * 0.7;
                float runes = smoothstep(0.55, 0.62, h11(floor((ang + Time * 0.05) / TAU * 28.0) + Seed)) *
                              exp(-pow((r - span * 0.68) / (0.025 * H + 0.2), 2.0));
                float hearth = exp(-r * r / (r0 * r0 * 9.0 + 1.0));
                col += T * Glow * (roots * 1.3 + ring * 0.9 + runes * 1.3 + hearth * 0.5) * glow * smoothstep(span * 1.3, span * 0.9, r);
            }
        }
    }
    float fall = P1.y;
    if (e > 0.5) {
        for (int i = 0; i < 18; i++) {
            float fi = float(i);
            float life = fract(Time * (0.06 + 0.04 * h11(fi)) * (0.4 + fall * 0.3) + h11(fi + 5.0));
            float a = TAU * h11(fi + 9.0) + life * 2.0;
            float rr = 0.4 * H * h11(fi + 11.0) * (1.0 - 0.3 * life) + 1.0;
            vec3 pos = vec3(cos(a) * rr, mix(BASE + 0.75 * H, BASE + 0.3, life * life), sin(a) * rr);
            col += T * mix(ColorA, ColorB, h11(fi + 2.0)) * pointGlow(ro, rd, pos, 0.18 + 0.01 * H, t0, t1) * (1.0 - life * 0.5) * 0.9 * leafy;
        }
    }
    {
        float a2 = dot(rd.xz, rd.xz);
        if (a2 > 1e-6) {
            for (int i = 0; i < 5; i++) {
                float fi = float(i);
                float a = TAU * fi / 5.0 + Seed;
                vec2 base = vec2(cos(a), sin(a)) * 0.28 * H;
                float s = dot(base - ro.xz, rd.xz) / a2;
                if (s > t0 && s < t1) {
                    vec3 pp = ro + rd * s;
                    float h = pp.y - BASE;
                    if (h > 0.0 && h < 0.7 * H) {
                        vec2 d = pp.xz - base;
                        col += T * Glow * exp(-dot(d, d) / (0.002 * H * H + 0.2)) * (1.0 - h / (0.7 * H)) * 0.12 * glow * leafy *
                               (0.6 + 0.4 * sin(Time * 0.8 + fi * 2.0));
                    }
                }
            }
        }
    }

    fragColor = vec4(col * Power, alpha);
}
