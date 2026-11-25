// Native Slang replay of the production reservoir. The fixture supplies light proposals and visibility.
struct TestWorld { uint risCandidates; float4 lightRebase; float4 lightGridOrigin; };
struct TestPush { uint lightGridCellAddr; };
struct LightGridCell { uint count; };
public struct Light { float3 pos; uint id; uint le; };
struct VisibilityResult { float3 transmittance; };
static TestWorld worldPush;
static TestPush pc;
static uint caseId;
static float3 rayOrigin, rayDirection;
static float rayLimit;

Light fixtureLight(uint id) {
    Light l;
    l.id = id;
    l.pos = float3((float(id % 5u) - 2.1) * 1.3, (id & 1u) == 0u ? 3.0 : -2.0,
                   float(id % 7u) - 3.5);
    uint r = (caseId * 13u + id * 19u) % 1984u;
    uint g = (caseId * 23u + id * 17u) % 1984u;
    uint b = (caseId * 11u + id * 41u) % 992u;
    l.le = caseId % 23u == 0u ? 0u : r | (g << 11u) | (b << 22u);
    return l;
}

bool findLightGridCell(float3 lookup, out LightGridCell cell, out int3 coord) {
    cell.count = 8u;
    coord = int3(floor(lookup));
    return pc.lightGridCellAddr != 0u;
}
void selectLightGridLight(LightGridCell cell, bool local, inout uint rng, out uint id) {
    id = uint(rndf(rng) * (local ? float(cell.count) : 16.0));
}
float3 lightHalfU(Light l) { return float3(.35, 0, 0); }
float3 lightHalfV(Light l) { return float3(0, 0, .45); }
float3 lightGeometricNormal(Light l) { return normalize(l.pos) * (l.id % 6u == 0u ? 1.0 : -1.0); }
float lightArea(Light l) { return .63; }
float proposalPdf(Light l, float3 le, LightGridCell cell, int3 coord, float local) {
    return (1.0 - local) / 16.0 + (l.id < cell.count ? local / float(cell.count) : 0.0);
}
VisibilityResult visibility(float3 origin, float3 direction, float limit) {
    rayOrigin = origin;
    rayDirection = direction;
    rayLimit = limit;
    VisibilityResult result;
    result.transmittance = caseId % 3u == 0u ? float3(0,0,0)
            : caseId % 3u == 1u ? float3(.3,.65,.9) : float3(1,1,1);
    return result;
}

// PRODUCTION_RESERVOIR

RWStructuredBuffer<uint> results;
[shader("compute")]
[numthreads(1,1,1)]
void risReplay(uint3 tid : SV_DispatchThreadID) {
    caseId = tid.x;
    uint seed = caseId * 2246822519u + 1u;
    uint proposalSeed = caseId * 3266489917u + 13u;
    uint counts[6] = {1,2,4,8,13,32};
    worldPush.risCandidates = counts[caseId % 6u];
    worldPush.lightRebase = float4(.13,-.31,.21,0);
    worldPush.lightGridOrigin = float4(0,0,0,16);
    pc.lightGridCellAddr = (caseId >> 1u) & 1u;
    float3 hitPos = float3(.25, .12 * float(caseId % 4u), -.375);
    float3 n = normalize(float3(-.08,1,.14));
    float3 v = normalize(float3(.05,.7,.61));
    float3 rd = -v;
    bool twoSided = caseId % 5u == 0u;
    float rough = .02 + .98 * float(caseId % 31u) / 30.0;
    float sss = twoSided || caseId % 3u == 0u ? 0.0 : .65;
    float3 albedo = float3(.71,.44,.29);
    float3 f0 = twoSided ? float3(0,0,0) : float3(.04,.05,.09);
    rayOrigin = rayDirection = float3(0,0,0);
    rayLimit = -1.0;
    Reservoir r = risInitial(hitPos, n, v, rd, albedo, f0, rough, twoSided, sss, seed, proposalSeed);
    float3 rgb = SHADE_SELECTED;
    uint i = caseId * 19u;
    results[i+0] = asuint(r.pos.x); results[i+1] = asuint(r.pos.y); results[i+2] = asuint(r.pos.z);
    results[i+3] = asuint(r.M); results[i+4] = asuint(r.W); results[i+5] = asuint(r.wSum); results[i+6] = asuint(r.phat);
    results[i+7] = seed; results[i+8] = proposalSeed;
    results[i+9] = asuint(rgb.x); results[i+10] = asuint(rgb.y); results[i+11] = asuint(rgb.z);
    results[i+12] = asuint(rayOrigin.x); results[i+13] = asuint(rayOrigin.y); results[i+14] = asuint(rayOrigin.z);
    results[i+15] = asuint(rayDirection.x); results[i+16] = asuint(rayDirection.y); results[i+17] = asuint(rayDirection.z);
    results[i+18] = asuint(rayLimit);
}

[shader("compute")]
[numthreads(1,1,1)]
void lightDecode(uint3 tid : SV_DispatchThreadID) {
    uint r = tid.x;
    uint g = (tid.x + 127u) % 1984u;
    uint b = tid.x % 992u;
    Light l = fixtureLight(0u);
    l.le = r | (g << 11u) | (b << 22u);
    float3 value = lightRadiance(l);
    results[tid.x * 3u] = asuint(value.x);
    results[tid.x * 3u + 1u] = asuint(value.y);
    results[tid.x * 3u + 2u] = asuint(value.z);
}
