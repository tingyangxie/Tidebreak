package io.tidebreak;

/** Small drawing API shared by Android Canvas and the optional desktop preview. */
interface Surface {
  String[] IMAGES = {
    "fleet",
    "ocean0",
    "ocean1",
    "ocean2",
    "coast",
    "swell",
    "ray",
    "light",
    "glow",
    "rescue",
    "impact",
    "ocean3",
    "relics",
    "pennants",
    "surf"
  };
  int[] MAPS = {1, 2, 3, 11};
  int RELICS = 12, PENNANTS = 13, SURF = 14;

  void push(double x, double y, double radians);

  void pop();

  void sector(double x, double y, double radius, double angle, double half, int color);

  void alpha(double opacity);

  void box(double x, double y, double width, double height, int argb);

  void line(double x, double y, double x2, double y2, double width, int argb);

  void circle(double x, double y, double radius, double stroke, int argb);

  void text(String s, double x, double y, double size, int argb, boolean bold);

  void image(
      int id, int sx, int sy, int sw, int sh, double x, double y, double width, double height);

  void shade(double x, double y, double width, double height, int from, int to, boolean vertical);
}
