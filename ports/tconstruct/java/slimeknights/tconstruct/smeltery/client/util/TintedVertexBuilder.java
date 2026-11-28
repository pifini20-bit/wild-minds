package slimeknights.tconstruct.smeltery.client.util;

import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * Vertex builder wrapper that tints all quads passed in.
 */
public class TintedVertexBuilder implements VertexConsumer {
  private final VertexConsumer inner;
  private final int tintRed;
  private final int tintGreen;
  private final int tintBlue;
  private final int tintAlpha;

  @Override
  public VertexConsumer addVertex(float x, float y, float z) {
    inner.addVertex(x, y, z);
    return this;
  }

  @Override
  public VertexConsumer setColor(int red, int green, int blue, int alpha) {
    inner.setColor((red * tintRed) / 255, (green * tintGreen) / 255, (blue * tintBlue) / 255, (alpha * tintAlpha) / 255);
    return this;
  }

  @Override
  public VertexConsumer setColor(int color) {
    int a = color >>> 24 & 255;
    int r = color >>> 16 & 255;
    int g = color >>> 8 & 255;
    int b = color & 255;
    return setColor(r, g, b, a);
  }

  @Override
  public VertexConsumer setUv(float u, float v) {
    inner.setUv(u, v);
    return this;
  }

  @Override
  public VertexConsumer setUv1(int u, int v) {
    inner.setUv1(u, v);
    return this;
  }

  @Override
  public VertexConsumer setUv2(int u, int v) {
    inner.setUv2(u, v);
    return this;
  }

  @Override
  public VertexConsumer setNormal(float x, float y, float z) {
    inner.setNormal(x, y, z);
    return this;
  }

  @Override
  public VertexConsumer setLineWidth(float width) {
    inner.setLineWidth(width);
    return this;
  }

  public TintedVertexBuilder(final VertexConsumer inner, final int tintRed, final int tintGreen, final int tintBlue, final int tintAlpha) {
    this.inner = inner;
    this.tintRed = tintRed;
    this.tintGreen = tintGreen;
    this.tintBlue = tintBlue;
    this.tintAlpha = tintAlpha;
  }
}
