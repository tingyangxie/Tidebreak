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
    "surf",
    "sigils",
    "atlas",
    "horizon",
    "clipper",
    "wordmark",
    "sealight",
    "journal",
    "engravings",
    "tempest",
    "broadside",
    "steel",
    "squall",
    "gale",
    "crossing",
    "callsign"
  };
  int[] MAPS = {1, 2, 3, 11};
  int RELICS = 12,
      PENNANTS = 13,
      SURF = 14,
      SIGILS = 15,
      ATLAS = 16,
      HORIZON = 17,
      CLIPPER = 18,
      WORDMARK = 19,
      SEALIGHT = 20,
      JOURNAL = 21,
      ENGRAVINGS = 22,
      TEMPEST = 23,
      GUNSHIPS = 24,
      STEEL = 25,
      SQUALL = 26,
      GALE_ART = 27,
      CROSSING = 28,
      CALLSIGN = 29;

  void push(double x, double y, double radians);

  void pop();

  void scale(double factor);

  void mirror();

  // Multiply opacity for pictures, lettering and solid shapes. Restore to 1 after use.
  void opacity(double amount);

  void clip(double x, double y, double width, double height);

  // Horizontal spans meet without double painting translucent interiors.
  default void slab(double x, double y, double w, double h, double cut, int color) {
    double left = x - w * .5, top = y - h * .5;
    if (cut <= 0) {
      box(left, top, w, h, color);
      return;
    }
    double half = cut / 2;
    box(left + cut, top, w - 2 * cut, half, color);
    box(left + half, top + half, w - cut, half, color);
    box(left, top + cut, w, h - 2 * cut, color);
    box(left + half, top + h - cut, w - cut, half, color);
    box(left + cut, top + h - half, w - 2 * cut, half, color);
  }

  void sector(double x, double y, double radius, double angle, double half, int color);

  void alpha(double opacity);

  void box(double x, double y, double width, double height, int argb);

  void line(double x, double y, double x2, double y2, double width, int argb);

  void circle(double x, double y, double radius, double stroke, int argb);

  double measure(String text, double size, boolean bold);

  void text(String s, double x, double y, double size, int argb, boolean bold);

  void image(
      int id, int sx, int sy, int sw, int sh, double x, double y, double width, double height);

  void shade(double x, double y, double width, double height, int from, int to, boolean vertical);
}
