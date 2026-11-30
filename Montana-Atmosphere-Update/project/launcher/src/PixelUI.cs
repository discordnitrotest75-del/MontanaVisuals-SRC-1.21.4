// Montana Launcher - pixel font and pixel icons (black / white theme).
// Drawn from code: no font files, no icon font dependency. C# 5 compatible.
using System;
using System.Collections.Generic;
using System.Drawing;
using System.Drawing.Drawing2D;

namespace MontanaLauncher
{
    // 5x7 bitmap font: Latin, digits, Cyrillic capitals and basic punctuation.
    static class Pixel
    {
        static readonly Dictionary<char, string[]> map = new Dictionary<char, string[]>();
        static void Add(string chars, string rows) { var r = rows.Split('|'); foreach (char c in chars) map[c] = r; }
        static Pixel()
        {
            Add("AА", ".XXX.|X...X|X...X|XXXXX|X...X|X...X|X...X");
            Add("BВ", "XXXX.|X...X|X...X|XXXX.|X...X|X...X|XXXX.");
            Add("CС", ".XXX.|X...X|X....|X....|X....|X...X|.XXX.");
            Add("D", "XXXX.|X...X|X...X|X...X|X...X|X...X|XXXX.");
            Add("EЕЁ", "XXXXX|X....|X....|XXXX.|X....|X....|XXXXX");
            Add("F", "XXXXX|X....|X....|XXXX.|X....|X....|X....");
            Add("G", ".XXX.|X...X|X....|X.XXX|X...X|X...X|.XXXX");
            Add("HН", "X...X|X...X|X...X|XXXXX|X...X|X...X|X...X");
            Add("I", ".XXX.|..X..|..X..|..X..|..X..|..X..|.XXX.");
            Add("J", "..XXX|...X.|...X.|...X.|...X.|X..X.|.XX..");
            Add("KК", "X...X|X..X.|X.X..|XX...|X.X..|X..X.|X...X");
            Add("L", "X....|X....|X....|X....|X....|X....|XXXXX");
            Add("MМ", "X...X|XX.XX|X.X.X|X.X.X|X...X|X...X|X...X");
            Add("N", "X...X|X...X|XX..X|X.X.X|X..XX|X...X|X...X");
            Add("OО0", ".XXX.|X...X|X...X|X...X|X...X|X...X|.XXX.");
            Add("PР", "XXXX.|X...X|X...X|XXXX.|X....|X....|X....");
            Add("Q", ".XXX.|X...X|X...X|X...X|X.X.X|X..X.|.XX.X");
            Add("R", "XXXX.|X...X|X...X|XXXX.|X.X..|X..X.|X...X");
            Add("S", ".XXXX|X....|X....|.XXX.|....X|....X|XXXX.");
            Add("TТ", "XXXXX|..X..|..X..|..X..|..X..|..X..|..X..");
            Add("U", "X...X|X...X|X...X|X...X|X...X|X...X|.XXX.");
            Add("V", "X...X|X...X|X...X|X...X|X...X|.X.X.|..X..");
            Add("W", "X...X|X...X|X...X|X.X.X|X.X.X|X.X.X|.X.X.");
            Add("XХ", "X...X|X...X|.X.X.|..X..|.X.X.|X...X|X...X");
            Add("Y", "X...X|X...X|.X.X.|..X..|..X..|..X..|..X..");
            Add("Z", "XXXXX|....X|...X.|..X..|.X...|X....|XXXXX");
            Add("1", "..X..|.XX..|..X..|..X..|..X..|..X..|.XXX.");
            Add("2", ".XXX.|X...X|....X|...X.|..X..|.X...|XXXXX");
            Add("3З", "XXXX.|....X|....X|.XXX.|....X|....X|XXXX.");
            Add("4", "...X.|..XX.|.X.X.|X..X.|XXXXX|...X.|...X.");
            Add("5", "XXXXX|X....|XXXX.|....X|....X|X...X|.XXX.");
            Add("6", "..XX.|.X...|X....|XXXX.|X...X|X...X|.XXX.");
            Add("7", "XXXXX|....X|...X.|..X..|.X...|.X...|.X...");
            Add("8", ".XXX.|X...X|X...X|.XXX.|X...X|X...X|.XXX.");
            Add("9", ".XXX.|X...X|X...X|.XXXX|....X|...X.|.XX..");
            Add("Б", "XXXXX|X....|X....|XXXX.|X...X|X...X|XXXX.");
            Add("Г", "XXXXX|X....|X....|X....|X....|X....|X....");
            Add("Д", ".XXX.|.X.X.|.X.X.|.X.X.|.X.X.|XXXXX|X...X");
            Add("Ж", "X.X.X|X.X.X|.XXX.|..X..|.XXX.|X.X.X|X.X.X");
            Add("И", "X...X|X...X|X..XX|X.X.X|XX..X|X...X|X...X");
            Add("Й", ".X.X.|..X..|X...X|X..XX|X.X.X|XX..X|X...X");
            Add("Л", "..XXX|.X..X|.X..X|.X..X|.X..X|.X..X|X...X");
            Add("П", "XXXXX|X...X|X...X|X...X|X...X|X...X|X...X");
            Add("У", "X...X|X...X|X...X|.XXXX|....X|....X|XXXX.");
            Add("Ф", "..X..|.XXX.|X.X.X|X.X.X|X.X.X|.XXX.|..X..");
            Add("Ц", "X..X.|X..X.|X..X.|X..X.|X..X.|XXXXX|....X");
            Add("Ч", "X...X|X...X|X...X|.XXXX|....X|....X|....X");
            Add("Ш", "X...X|X...X|X.X.X|X.X.X|X.X.X|X.X.X|XXXXX");
            Add("Щ", "X.X.X|X.X.X|X.X.X|X.X.X|X.X.X|XXXXX|....X");
            Add("Ъ", "XX...|.X...|.X...|.XXX.|.X..X|.X..X|.XXX.");
            Add("Ы", "X...X|X...X|X...X|XXX.X|X.X.X|X.X.X|XXX.X");
            Add("Ь", "X....|X....|X....|XXXX.|X...X|X...X|XXXX.");
            Add("Э", "XXXX.|....X|....X|.XXXX|....X|....X|XXXX.");
            Add("Ю", "X..X.|X.X.X|X.X.X|XXX.X|X.X.X|X.X.X|X..X.");
            Add("Я", ".XXXX|X...X|X...X|.XXXX|..X.X|.X..X|X...X");
            Add(".", ".|.|.|.|.|.|X");
            Add(",", ".|.|.|.|.|X|X");
            Add(":", ".|.|X|.|.|X|.");
            Add("·", ".|.|.|X|.|.|.");
            Add("!", "X|X|X|X|X|.|X");
            Add("?", ".XXX.|X...X|....X|...X.|..X..|.....|..X..");
            Add("/", "....X|....X|...X.|..X..|.X...|X....|X....");
            Add("-", "...|...|...|XXX|...|...|...");
            Add("+", ".....|..X..|..X..|XXXXX|..X..|..X..|.....");
            Add("%", "XX..X|XX..X|...X.|..X..|.X...|X..XX|X..XX");
            Add("(", ".X|X.|X.|X.|X.|X.|.X");
            Add(")", "X.|.X|.X|.X|.X|.X|X.");
            Add("×", "...|...|X.X|.X.|X.X|...|...");
            Add("_", "....|....|....|....|....|....|XXXX");
        }
        static string Norm(string s) { return (s ?? "").Replace("…", "...").ToUpperInvariant(); }
        // Width of the text in pixels for a given cell size (one cell = one font pixel).
        public static float Measure(string s, float cell)
        {
            s = Norm(s); float w = 0;
            foreach (char ch in s) { string[] g; w += (map.TryGetValue(ch, out g) ? g[0].Length : 3) + 1; }
            return Math.Max(0, w - 1) * cell;
        }
        public static float Height(float cell) { return 7 * cell; }
        // Draws crisp pixel text. Horizontal alignment inside r; vertically centred.
        public static void Draw(Graphics g, string s, float cell, Color color, RectangleF r, StringAlignment align)
        {
            s = Norm(s); if (s.Length == 0 || color.A == 0) return;
            cell = Math.Max(1, (float)Math.Round(cell));
            float avail = r.Width;
            // Shrink by whole cells when the text does not fit, then clip trailing glyphs.
            while (cell > 1 && Measure(s, cell) > avail) cell--;
            float w = Measure(s, cell);
            float x = align == StringAlignment.Center ? r.X + (r.Width - w) / 2 : align == StringAlignment.Far ? r.Right - w : r.X;
            float y = r.Y + (r.Height - 7 * cell) / 2;
            x = (float)Math.Round(x); y = (float)Math.Round(y);
            var rects = new List<RectangleF>(s.Length * 12);
            foreach (char ch in s)
            {
                string[] glyph;
                if (!map.TryGetValue(ch, out glyph)) { x += 4 * cell; continue; }
                if (x + glyph[0].Length * cell > r.Right + 0.5f) break;
                for (int i = 0; i < glyph.Length; i++)
                    for (int j = 0; j < glyph[i].Length; j++)
                        if (glyph[i][j] == 'X') rects.Add(new RectangleF(x + j * cell, y + i * cell, cell, cell));
                x += (glyph[0].Length + 1) * cell;
            }
            if (rects.Count == 0) return;
            var mode = g.SmoothingMode; var offset = g.PixelOffsetMode;
            g.SmoothingMode = SmoothingMode.None; g.PixelOffsetMode = PixelOffsetMode.Half;
            using (var b = new SolidBrush(color)) g.FillRectangles(b, rects.ToArray());
            g.SmoothingMode = mode; g.PixelOffsetMode = offset;
        }
    }

    // 9x9 pixel icons. Keys live in Glyphs (Visuals.cs).
    static class Icons
    {
        static readonly Dictionary<string, string[]> map = new Dictionary<string, string[]>();
        static void Add(string key, string rows) { map[key] = rows.Split('|'); }
        static Icons()
        {
            Add("home", "....X....|...XXX...|..XX.XX..|.XX...XX.|XX.....XX|.X.....X.|.X.XXX.X.|.X.X.X.X.|.XXX.XXX.");
            Add("user", "...XXX...|..X...X..|..X...X..|..X...X..|...XXX...|.........|..XXXXX..|.X.....X.|X.......X");
            Add("gear", "....X....|.X.XXX.X.|..X...X..|.X.....X.|XX..X..XX|.X.....X.|..X...X..|.X.XXX.X.|....X....");
            Add("folder", ".........|XXXX.....|X...X....|X....XXXX|X.......X|X.......X|X.......X|XXXXXXXXX|.........");
            Add("send", "........X|.....XXXX|..XXX..X.|XX....X..|.XX..X...|...XX....|....X....|....X....|.........");
            Add("close", "X.......X|.X.....X.|..X...X..|...X.X...|....X....|...X.X...|..X...X..|.X.....X.|X.......X");
            Add("min", ".........|.........|.........|.........|XXXXXXXXX|.........|.........|.........|.........");
            Add("max", "XXXXXXXXX|X.......X|X.......X|X.......X|X.......X|X.......X|X.......X|X.......X|XXXXXXXXX");
            Add("key", "..XXX....|.X...X...|.X...X...|.X...X...|..XXX....|...X.....|...XX....|...X.....|...XX....");
            Add("check", ".........|.........|........X|.......X.|X.....X..|.X...X...|..X.X....|...X.....|.........");
            Add("delete", "...XXX...|XXXXXXXXX|.X.....X.|.X.X.X.X.|.X.X.X.X.|.X.X.X.X.|.X.X.X.X.|.X.....X.|..XXXXX..");
            Add("refresh", "..XXXX...|.X....X.X|X......XX|X.....XXX|X........|X.......X|X......X.|.X....X..|..XXXX...");
            Add("search", ".XXXX....|X....X...|X....X...|X....X...|X....X...|.XXXX....|.....XX..|......XX.|.......XX");
            Add("down", ".........|.........|X.......X|.X.....X.|..X...X..|...X.X...|....X....|.........|.........");
            Add("right", "..X......|...X.....|....X....|.....X...|......X..|.....X...|....X....|...X.....|..X......");
            Add("game", "XXXXXXXXX|X.......X|X.......X|X.......X|X.......X|XXXXXXXXX|....X....|...XXX...|.........");
            Add("paste", "..XXXXX..|XXX...XXX|X.......X|X.XXXXX.X|X.......X|X.XXXXX.X|X.......X|X.XXX...X|XXXXXXXXX");
            Add("doc", "XXXXX....|X...XX...|X...X.X..|X...XXXX.|X......X.|X.XXXX.X.|X......X.|X.XXXX.X.|XXXXXXXX.");
            Add("image", "XXXXXXXXX|X.......X|X.XX....X|X.XX....X|X....X..X|X...XXX.X|X..XXXXXX|XXXXXXXXX|.........");
            Add("add", "....X....|....X....|....X....|....X....|XXXXXXXXX|....X....|....X....|....X....|....X....");
            Add("layers", "....X....|..XX.XX..|XX.....XX|..XX.XX..|X...X...X|.XX...XX.|...XXX...|.........|.........");
            Add("play", "XX.......|XXXX.....|XXXXXX...|XXXXXXXX.|XXXXXXXXX|XXXXXXXX.|XXXXXX...|XXXX.....|XX.......");
            Add("globe", "...XXX...|.XX.X.XX.|.X..X..X.|XXXXXXXXX|X...X...X|XXXXXXXXX|.X..X..X.|.XX.X.XX.|...XXX...");
        }
        public static bool Has(string key) { return key != null && map.ContainsKey(key); }
        // cell = size of one icon pixel; icon is centred inside r.
        public static void Draw(Graphics g, string key, Color color, RectangleF r, float cell)
        {
            string[] rows;
            if (key == null || !map.TryGetValue(key, out rows) || color.A == 0) return;
            cell = Math.Max(1, (float)Math.Round(cell));
            float x = (float)Math.Round(r.X + (r.Width - 9 * cell) / 2), y = (float)Math.Round(r.Y + (r.Height - 9 * cell) / 2);
            var rects = new List<RectangleF>(40);
            for (int i = 0; i < rows.Length; i++)
                for (int j = 0; j < rows[i].Length; j++)
                    if (rows[i][j] == 'X') rects.Add(new RectangleF(x + j * cell, y + i * cell, cell, cell));
            var mode = g.SmoothingMode; var offset = g.PixelOffsetMode;
            g.SmoothingMode = SmoothingMode.None; g.PixelOffsetMode = PixelOffsetMode.Half;
            using (var b = new SolidBrush(color)) g.FillRectangles(b, rects.ToArray());
            g.SmoothingMode = mode; g.PixelOffsetMode = offset;
        }
    }
}
