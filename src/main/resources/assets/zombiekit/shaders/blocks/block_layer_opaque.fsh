#version 330 core
#import <sodium:include/fog.glsl>

uniform sampler2D u_BlockTex;
uniform vec4 u_FogColor;
uniform float u_FogStart;
uniform float u_FogEnd;
in vec4 v_Color;
in vec3 v_Tint;
in vec2 v_LightUV;
in vec2 v_TexCoord;
in float v_MaterialMipBias;
#ifdef USE_FRAGMENT_DISCARD
in float v_MaterialAlphaCutoff;
#endif
#ifdef USE_FOG
in float v_FragDistance;
#else
const float v_FragDistance = 0.0;
#endif
layout(location=0) out vec4 fragColor;
layout(location=1) out vec4 zkMaterial;
layout(location=2) out vec4 zkLighting;

void main() {
    vec4 texel = texture(u_BlockTex, v_TexCoord, v_MaterialMipBias);
#ifdef USE_FRAGMENT_DISCARD
    if (texel.a < v_MaterialAlphaCutoff) discard;
#endif
#ifdef USE_VANILLA_COLOR_FORMAT
    vec4 color = texel * v_Color;
#else
    vec4 color = vec4(texel.rgb * v_Color.rgb * v_Color.a, texel.a);
#endif
    fragColor = _linearFog(color, v_FragDistance, u_FogColor, u_FogStart, u_FogEnd);
    zkMaterial = vec4(texel.rgb * v_Tint, 1.0);
    float visibility = _linearFog(vec4(1.0), v_FragDistance, vec4(0,0,0,u_FogColor.a), u_FogStart, u_FogEnd).r;
    zkLighting = vec4(v_LightUV, visibility, 0.25);
}
