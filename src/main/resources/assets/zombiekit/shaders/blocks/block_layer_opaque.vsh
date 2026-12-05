#version 330 core
#import <sodium:include/fog.glsl>
#import <sodium:include/chunk_vertex.glsl>
#import <sodium:include/chunk_matrices.glsl>
#import <sodium:include/chunk_material.glsl>

uniform int u_FogShape;
uniform vec3 u_RegionOffset;
uniform sampler2D u_LightTex;
out vec4 v_Color;
out vec3 v_Tint;
out vec2 v_LightUV;
out vec2 v_TexCoord;
out float v_MaterialMipBias;
#ifdef USE_FRAGMENT_DISCARD
out float v_MaterialAlphaCutoff;
#endif
#ifdef USE_FOG
out float v_FragDistance;
#endif

void main() {
    _vert_init();
    uvec3 section = (uvec3(_draw_id) >> uvec3(5u, 0u, 2u)) & uvec3(7u, 3u, 7u);
    vec3 position = _vert_position + (u_RegionOffset + vec3(section) * 16.0);
    gl_Position = u_ProjectionMatrix * u_ModelViewMatrix * vec4(position, 1.0);
#ifdef USE_FOG
    v_FragDistance = getFragDistance(u_FogShape, position);
#endif
    v_LightUV = clamp(vec2(_vert_tex_light_coord) / 256.0, vec2(0.5/16.0), vec2(15.5/16.0));
    v_Color = _vert_color * texture(u_LightTex, v_LightUV);
    v_Tint = _vert_color.rgb;
#ifndef USE_VANILLA_COLOR_FORMAT
    v_Tint *= _vert_color.a;
#endif
    v_TexCoord = _vert_tex_diffuse_coord;
    v_MaterialMipBias = _material_mip_bias(_material_params);
#ifdef USE_FRAGMENT_DISCARD
    v_MaterialAlphaCutoff = _material_alpha_cutoff(_material_params);
#endif
}
