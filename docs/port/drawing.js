// Translate the game's original Surface primitives to a Canvas 2D context.
function makePainter(board, pictures) {
  const pen = board.getContext('2d', {alpha: false});
  const colors = new Map(), widths = new Map();
  let imageAlpha = 1, opacity = 1;
  const color = argb => {
    let c = colors.get(argb);
    if (!c) {
      c = '#' + (((argb << 8) | (argb >>> 24)) >>> 0).toString(16).padStart(8, '0');
      if (colors.size > 1536) colors.clear();
      colors.set(argb, c);
    }
    return c;
  };
  const type = (size, bold) => (bold ? '700 ' : '400 ') + Math.max(1, Math.round(size)) + 'px TideGame, sans-serif';
  return {
    reset(w, h) {
      pen.setTransform(board.width / w, 0, 0, board.height / h, 0, 0);
      pen.imageSmoothingEnabled = false;
      pen.textBaseline = 'middle';
      pen.textAlign = 'center';
      pen.lineCap = 'square';
      pen.globalAlpha = imageAlpha = opacity = 1;
    },
    push(x, y, radians) {
      pen.save();
      pen.translate(x, y);
      if (radians !== 0) pen.rotate(radians);
    },
    pop() {
      pen.restore();
      pen.globalAlpha = opacity;
    },
    scale(factor) { pen.scale(factor, factor); },
    mirror() { pen.scale(-1, 1); },
    clip(x, y, w, h) {
      pen.beginPath();
      pen.rect(x, y, w, h);
      pen.clip();
    },
    opacity(value) { pen.globalAlpha = opacity = Math.max(0, Math.min(1, value)); },
    alpha(value) { imageAlpha = Math.max(0, Math.min(1, value)); },
    box(x, y, w, h, argb) {
      pen.fillStyle = color(argb);
      pen.fillRect(x, y, w, h);
    },
    circle(x, y, radius, stroke, argb) {
      if (radius <= 0) return;
      pen.beginPath();
      pen.arc(x, y, radius, 0, 2 * Math.PI);
      if (stroke > 0) {
        pen.strokeStyle = color(argb);
        pen.lineWidth = stroke;
        pen.stroke();
      } else {
        pen.fillStyle = color(argb);
        pen.fill();
      }
    },
    line(x, y, u, v, width, argb) {
      pen.beginPath();
      pen.moveTo(x, y);
      pen.lineTo(u, v);
      pen.strokeStyle = color(argb);
      pen.lineWidth = width;
      pen.stroke();
    },
    sector(x, y, r, a, half, argb) {
      if (r <= 0) return;
      pen.beginPath();
      pen.moveTo(x, y);
      pen.arc(x, y, r, a - half, a + half);
      pen.closePath();
      pen.fillStyle = color(argb);
      pen.fill();
    },
    measure(text, size, bold) {
      const font = type(size, bold);
      const key = font + '\n' + text;
      let n = widths.get(key);
      if (n === undefined) {
        pen.font = font;
        n = pen.measureText(text).width;
        if (widths.size > 1536) widths.clear();
        widths.set(key, n);
      }
      return n;
    },
    text(text, x, y, size, argb, bold) {
      pen.fillStyle = color(argb);
      pen.font = type(size, bold);
      pen.fillText(text, x, y);
    },
    image(id, sx, sy, sw, sh, x, y, w, h) {
      if (imageAlpha < 1) pen.globalAlpha = imageAlpha * opacity;
      const l = Math.round(x), t = Math.round(y);
      pen.drawImage(pictures[id], sx, sy, sw, sh, l, t, Math.round(x + w) - l, Math.round(y + h) - t);
      if (imageAlpha < 1) pen.globalAlpha = opacity;
    },
    shade(x, y, w, h, from, to, vertical) {
      const brush = pen.createLinearGradient(x, y, x + (vertical ? 0 : w), y + (vertical ? h : 0));
      brush.addColorStop(0, color(from));
      brush.addColorStop(1, color(to));
      pen.fillStyle = brush;
      pen.fillRect(x, y, w, h);
    }
  };
}
