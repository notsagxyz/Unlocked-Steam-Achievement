package io.github.unlocked.steam;

import java.awt.geom.Path2D;

/** Minimal SVG path-data parser (M L H V C S Q T Z, absolute and relative). */
final class SvgPath {
	private final String d;
	private int pos;

	private SvgPath(String d) {
		this.d = d;
	}

	static Path2D.Float parse(String d) {
		return new SvgPath(d).run();
	}

	private Path2D.Float run() {
		Path2D.Float path = new Path2D.Float(Path2D.WIND_NON_ZERO);
		char cmd = 'M';
		float x = 0, y = 0, startX = 0, startY = 0, lastCx = 0, lastCy = 0;
		char prev = ' ';
		while (true) {
			skipSeparators();
			if (pos >= d.length()) break;
			char c = d.charAt(pos);
			if (Character.isLetter(c)) {
				cmd = c;
				pos++;
			} else if (cmd == 'M') {
				cmd = 'L'; // extra coordinate pairs after M are line-tos
			} else if (cmd == 'm') {
				cmd = 'l';
			}
			boolean rel = Character.isLowerCase(cmd);
			float ox = rel ? x : 0, oy = rel ? y : 0;
			switch (Character.toUpperCase(cmd)) {
				case 'M' -> {
					x = ox + num();
					y = oy + num();
					path.moveTo(x, y);
					startX = x;
					startY = y;
				}
				case 'L' -> {
					x = ox + num();
					y = oy + num();
					path.lineTo(x, y);
				}
				case 'H' -> {
					x = ox + num();
					path.lineTo(x, y);
				}
				case 'V' -> {
					y = oy + num();
					path.lineTo(x, y);
				}
				case 'C' -> {
					float x1 = ox + num(), y1 = oy + num(), x2 = ox + num(), y2 = oy + num();
					x = ox + num();
					y = oy + num();
					path.curveTo(x1, y1, x2, y2, x, y);
					lastCx = x2;
					lastCy = y2;
				}
				case 'S' -> {
					boolean smooth = "CcSs".indexOf(prev) >= 0;
					float x1 = smooth ? 2 * x - lastCx : x, y1 = smooth ? 2 * y - lastCy : y;
					float x2 = ox + num(), y2 = oy + num();
					x = ox + num();
					y = oy + num();
					path.curveTo(x1, y1, x2, y2, x, y);
					lastCx = x2;
					lastCy = y2;
				}
				case 'Q' -> {
					float x1 = ox + num(), y1 = oy + num();
					x = ox + num();
					y = oy + num();
					path.quadTo(x1, y1, x, y);
					lastCx = x1;
					lastCy = y1;
				}
				case 'T' -> {
					boolean smooth = "QqTt".indexOf(prev) >= 0;
					float x1 = smooth ? 2 * x - lastCx : x, y1 = smooth ? 2 * y - lastCy : y;
					x = ox + num();
					y = oy + num();
					path.quadTo(x1, y1, x, y);
					lastCx = x1;
					lastCy = y1;
				}
				case 'Z' -> {
					path.closePath();
					x = startX;
					y = startY;
				}
				default -> throw new IllegalArgumentException("Unsupported SVG command " + cmd);
			}
			prev = cmd;
		}
		return path;
	}

	private void skipSeparators() {
		while (pos < d.length() && (Character.isWhitespace(d.charAt(pos)) || d.charAt(pos) == ',')) pos++;
	}

	private float num() {
		skipSeparators();
		int start = pos;
		if (pos < d.length() && (d.charAt(pos) == '-' || d.charAt(pos) == '+')) pos++;
		boolean dot = false;
		while (pos < d.length()) {
			char c = d.charAt(pos);
			if (Character.isDigit(c)) {
				pos++;
			} else if (c == '.' && !dot) {
				dot = true;
				pos++;
			} else if ((c == 'e' || c == 'E') && pos + 1 < d.length()) {
				pos++;
				if (d.charAt(pos) == '-' || d.charAt(pos) == '+') pos++;
			} else {
				break;
			}
		}
		return Float.parseFloat(d.substring(start, pos));
	}
}
