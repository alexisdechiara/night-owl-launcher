# Découpe les planches : le fond en JPEG, chaque calque en PNG rogné, et la liste des mouvements avec leurs positions.
param($Entree, $Fonds, $Calques, $Noms)
Add-Type -ReferencedAssemblies System.Drawing -TypeDefinition @'
using System; using System.Collections.Generic; using System.Drawing; using System.Drawing.Imaging; using System.IO; using System.Linq; using System.Runtime.InteropServices;
public static class Planche {
    const int L = 2560, H = 880;
    public static void Couper(string nom, string entree, string fonds, string calques) {
        foreach (string f in Directory.GetFiles(calques, nom + "_*.png")) File.Delete(f);
        var jpeg = ImageCodecInfo.GetImageEncoders().First(c => c.MimeType == "image/jpeg");
        var q = new EncoderParameters(1); q.Param[0] = new EncoderParameter(Encoder.Quality, 90L);
        using (var b = new Bitmap(entree + "/" + nom + ".png")) {
            using (var r = b.Clone(new Rectangle(0, 0, L, H), PixelFormat.Format24bppRgb)) r.Save(fonds + "/" + nom + ".jpg", jpeg, q);
            var d = b.LockBits(new Rectangle(0, 0, b.Width, b.Height), ImageLockMode.ReadOnly, PixelFormat.Format32bppArgb);
            var sortie = new List<string>(); var zones = new Dictionary<string, Rectangle>(); var ligne = new int[L];
            foreach (string s in File.ReadAllLines(entree + "/" + nom + ".txt")) {
                var p = s.Split(';'); if (p[0] != "S") { if (s != "") sortie.Add(s); continue; }
                int k = int.Parse(p[1]), x0 = L, x1 = -1, y0 = H, y1 = -1;
                for (int y = 0; y < H; y++) {
                    Marshal.Copy(IntPtr.Add(d.Scan0, ((k + 1) * H + y) * d.Stride), ligne, 0, L);
                    for (int x = 0; x < L; x++) if (((uint) ligne[x] >> 24) > 2) { if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; y1 = y; }
                }
                if (x1 < 0) { Console.WriteLine("calque vide : " + nom + " " + k); continue; }
                zones[p[1]] = Rectangle.FromLTRB(x0, y0, x1 + 1, y1 + 1);
                sortie.Add("S;" + k + ";" + x0 + ";" + y0 + ";" + string.Join(";", p.Skip(2)));
            }
            b.UnlockBits(d);
            foreach (var z in zones) { var r = z.Value; r.Offset(0, (int.Parse(z.Key) + 1) * H); using (var c = b.Clone(r, PixelFormat.Format32bppArgb)) c.Save(calques + "/" + nom + "_" + z.Key + ".png", ImageFormat.Png); }
            File.WriteAllText(calques + "/" + nom + ".txt", string.Join("\n", sortie) + "\n");
            Console.WriteLine(nom + " : " + zones.Count + " calques");
        }
    }
}
'@
foreach ($n in $Noms.Split(',')) { [Planche]::Couper($n, $Entree, $Fonds, $Calques) }
