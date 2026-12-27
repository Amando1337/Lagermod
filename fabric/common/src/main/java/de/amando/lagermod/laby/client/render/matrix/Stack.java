package de.amando.lagermod.laby.client.render.matrix;

import org.joml.Matrix3x2fStack;

/** Verschieben und Vergrößern beim Zeichnen. */
public record Stack(Matrix3x2fStack pose) {

  public void push() {
    this.pose.pushMatrix();
  }

  public void pop() {
    this.pose.popMatrix();
  }

  public void translate(float x, float y, float z) {
    this.pose.translate(x, y);
  }

  public void scale(float x, float y, float z) {
    this.pose.scale(x, y);
  }
}
