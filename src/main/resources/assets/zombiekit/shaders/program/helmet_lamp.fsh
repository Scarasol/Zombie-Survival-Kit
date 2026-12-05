#version 150

uniform sampler2D DiffuseSampler;
uniform sampler2D WorldDepth;
uniform sampler2D BlockLightmap;
uniform sampler2D TerrainDepth;
uniform sampler2D TerrainBase;
uniform sampler2D Material;
uniform sampler2D LightUV;
uniform int TerrainPhase;
uniform mat4 InverseViewProjection;
uniform mat4 ViewProjection;
uniform vec3 LampOrigin;
uniform vec3 LampDirection;
uniform float LampRange;
uniform float CameraMounted;
in vec2 texCoord;
out vec4 fragColor;

// Test the visible depth along the light ray, including obstructions seen in third person.
float visibility(vec3 surface) {
    float transmission = 1.0;
    for (int i = 1; i < 10; ++i) {
        vec3 samplePos = mix(LampOrigin, surface, float(i) / 10.0);
        vec4 clip = ViewProjection * vec4(samplePos, 1.0);
        if (clip.w <= 0.0) continue;
        vec3 ndc = clip.xyz / clip.w;
        if (any(greaterThanEqual(abs(ndc.xy), vec2(1.0)))) continue;
        float depth = texture(WorldDepth, ndc.xy * 0.5 + 0.5).r;
        // Only a surface close to this ray can block it; ignore unrelated foreground silhouettes.
        vec4 hit = InverseViewProjection * vec4(ndc.xy, depth * 2.0 - 1.0, 1.0);
        float gap = length(samplePos - hit.xyz / hit.w);
        if (ndc.z > depth * 2.0 - 1.0) {
            float blocked = smoothstep(0.04, 0.12, gap) * (1.0 - smoothstep(0.4, 0.65, gap));
            transmission = min(transmission, 1.0 - blocked);
        }
    }
    return transmission;
}

float depthAt(ivec2 pixel) {
    return texelFetch(WorldDepth, clamp(pixel, ivec2(0), textureSize(WorldDepth, 0) - 1), 0).r;
}

vec3 unproject(vec2 uv, float depth) {
    vec4 p = InverseViewProjection * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    return p.xyz / p.w;
}

// The selection outline expands the block slightly and can cover adjacent pixels.
bool atTerrainDepth(ivec2 pixel, float depth, float tolerance) {
    pixel = clamp(pixel, ivec2(0), textureSize(TerrainDepth, 0) - 1);
    return abs(texelFetch(LightUV, pixel, 0).a - 0.25) < 0.003
        && abs(texelFetch(TerrainDepth, pixel, 0).r - depth) <= tolerance;
}

// Projected depth is affine on a flat face. Extrapolate from each side and
// take the tangent on the side that predicts the center pixel's depth.
vec3 faceTangent(ivec2 pixel, ivec2 axis, vec2 texel, float depth, vec3 surface) {
    float a = depthAt(pixel - axis);
    float b = depthAt(pixel + axis);
    float errorA = abs((2.0 * a - depthAt(pixel - 2 * axis)) - depth);
    float errorB = abs((2.0 * b - depthAt(pixel + 2 * axis)) - depth);
    if (errorA < errorB)
        return surface - unproject(texCoord - vec2(axis) * texel, a);
    return unproject(texCoord + vec2(axis) * texel, b) - surface;
}

void main() {
    fragColor = texture(DiffuseSampler, texCoord);
    ivec2 size = textureSize(WorldDepth, 0);
    ivec2 pixel = ivec2(texCoord * vec2(size));
    float depth = depthAt(pixel);
    if (depth >= 1.0) return;
    if (TerrainPhase != 0) {
        if (TerrainPhase == 1 && !atTerrainDepth(pixel, depth, 0.0)) return;
        if (TerrainPhase == 2) {
            if (atTerrainDepth(pixel, depth, 0.0)) return;
            float tolerance = 0.002 * (1.0 - depth);
            for (int y = -1; y <= 1; ++y)
                for (int x = -1; x <= 1; ++x)
                    if (atTerrainDepth(pixel + ivec2(x,y), depth, tolerance)) return;
        }
    }
    vec3 surface = unproject(texCoord, depth);
    vec3 ray = surface - LampOrigin;
    float distSquared = max(dot(ray, ray), 1e-8);
    vec3 direction = ray * inversesqrt(distSquared);
    float angle = dot(direction, LampDirection);
    // At 10 blocks, the spot spans 5 blocks and the surrounding spill spans 9.
    float spill = smoothstep(cos(radians(24.23)), cos(radians(11.5)), angle);
    float spot = smoothstep(cos(radians(14.04)), cos(radians(4.3)), angle);
    float cone = mix(spot, spill, 0.45);
    if (cone <= 0.0) return;
    vec2 texel = 1.0 / vec2(size);
    vec3 normal = cross(faceTangent(pixel, ivec2(1, 0), texel, depth, surface),
                        faceTangent(pixel, ivec2(0, 1), texel, depth, surface));
    normal *= inversesqrt(max(dot(normal, normal), 1e-20));
    normal = faceforward(normal, surface, normal);
    float incidence = max(dot(normal, -direction), 0.0);
    // At the reference distance a directly lit wall reaches half the tone-mapped intensity.
    float intensity = LampRange * LampRange;
    // The camera depth already resolves visibility for the wearer's own view.
    float transmission = CameraMounted > 0.5 ? 1.0 : visibility(surface);
    float irradiance = intensity * cone * incidence * transmission / distSquared;
    // Compress irradiance into the vanilla lightmap's display range.
    float light = irradiance / (1.0 + irradiance);
    // The lightmap's bottom row is block light alone. Preserve the surface's colour ratios.
    float level = 14.0 * sqrt(light);
    if (TerrainPhase == 1) {
        vec3 lighting = texelFetch(LightUV, pixel, 0).rgb;
        float raised = max(lighting.x, (level + 0.5) / 16.0);
        vec3 delta = texture(BlockLightmap, vec2(raised, lighting.y)).rgb
                   - texture(BlockLightmap, lighting.xy).rgb;
        vec3 relit = texelFetch(TerrainBase, pixel, 0).rgb
                   + texelFetch(Material, pixel, 0).rgb * max(delta, 0.0) * lighting.z;
        fragColor.rgb = max(fragColor.rgb, relit);
        return;
    }
    int lo = int(floor(level));
    vec3 blockLight = mix(texelFetch(BlockLightmap, ivec2(lo, 0), 0).rgb,
                          texelFetch(BlockLightmap, ivec2(lo + 1, 0), 0).rgb, fract(level));
    vec3 ambient = texelFetch(BlockLightmap, ivec2(0), 0).rgb;
    vec3 color = fragColor.rgb;
    float value = max(color.r, max(color.g, color.b));
    float exposure = pow(max(value, 1.0 / 255.0), -0.75);
    vec3 added = color * exposure * max(blockLight - ambient, 0.0) * (1.0 - value);
    // Dither only the light contribution so sub-byte gradients fade into the original scene.
    float noise = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    fragColor.rgb += floor(added * 255.0 + noise) / 255.0;
}
