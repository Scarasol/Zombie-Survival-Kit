#version 150
#extension GL_ARB_explicit_attrib_location : require
#moj_import <fog.glsl>

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
in float vertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;
in vec3 zkTint;
in vec2 zkLightUV;
layout(location=0) out vec4 fragColor;
layout(location=1) out vec4 zkMaterial;
layout(location=2) out vec4 zkLighting;

void main() {
    vec4 texel = texture(Sampler0, texCoord0) * ColorModulator;
    fragColor = linear_fog(texel * vertexColor, vertexDistance, FogStart, FogEnd, FogColor);
    zkMaterial = vec4(texel.rgb * zkTint, 1.0);
    zkLighting = vec4(zkLightUV, linear_fog(vec4(1.0), vertexDistance, FogStart, FogEnd,
                                             vec4(0,0,0,FogColor.a)).r, 0.25);
}
