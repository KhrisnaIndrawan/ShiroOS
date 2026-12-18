package com.stradaos.launcher;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

/** Stable releases from the ShiroOS fork. Only versioned assets under this repo are used. */
public class Updates {

    public static final String OWNER = "KhrisnaIndrawan";
    public static final String REPO = "ShiroOS";
    public static final String REPO_URL = "https://github.com/" + OWNER + "/" + REPO;
    public static final String RELEASES_URL = REPO_URL + "/releases/latest";
    /** Página oficial (GitHub Pages). Con el repositorio, las únicas fuentes oficiales de StradaOS. */
    public static final String SITE_URL = "https://stradaos.org/";   // dominio propio desde la 2.51 (antes OWNER.github.io/REPO, que redirige)
    /** Ficha de StradaOS en Google Play (mismo paquete que la de GitHub). */
    public static final String PLAY_URL = "https://play.google.com/store/apps/details?id=com.stradaos.launcher";
    /** Ficha de StradaOS Link en Google Play (P5): la versión de Play manda ahí el código QR del panel del celular. */
    public static final String LINK_PLAY_URL = "https://play.google.com/store/apps/details?id=com.stradaos.link";

    /**
     * 2.41: aviso contra estafas en la ventana de «Nueva versión» (stradaos.com se hizo pasar por el sitio oficial y
     * cobraba por un «StradaOS Pro»). Sale siempre, salvo que las notas de la versión nueva traigan una línea
     * «[](#sin-aviso)». Para retirarlo cuando todo vuelva a la normalidad basta con poner esa línea en
     * changelogs/X.md de la próxima versión: así también lo dejan de mostrar las 2.41 ya instaladas, sin tocar el
     * código. (Las versiones anteriores convierten esa línea en una línea en blanco.)
     */
    public static boolean scamNotice(String notes) {
        return notes == null || !notes.contains("[](#sin-aviso)");
    }
    public static final String ISSUES_URL = REPO_URL + "/issues";
    public static final String DONATE_DEFAULT = "https://github.com/lordnordic-debug/StradaOS#-apoya-el-proyecto";
    /** Único lugar del que se descarga el APK (los Releases del repositorio). */
    static final String APK_PREFIX = REPO_URL + "/releases/download/v";

    static final String PACKAGE = "com.shiroos.launcher";
    static final String CERT_SHA256 = "949965289766306e9e747c79be05b2886d2512f44d605588ba30412a94e394e2";
    static final String API = "https://api.github.com/repos/" + OWNER + "/" + REPO + "/releases/latest";

    static String sha256(byte[] data) throws java.security.NoSuchAlgorithmException {
        byte[] digest = java.security.MessageDigest.getInstance("SHA-256").digest(data);
        StringBuilder hex = new StringBuilder(64);
        for (byte b : digest) hex.append(Integer.toHexString((b & 255) + 256).substring(1));
        return hex.toString();
    }

    static boolean signedRelease(android.content.pm.PackageInfo info) throws java.security.NoSuchAlgorithmException {
        return info != null && PACKAGE.equals(info.packageName)
                && info.signatures != null && info.signatures.length == 1
                && CERT_SHA256.equals(sha256(info.signatures[0].toByteArray()))
                && info.applicationInfo != null
                && (info.applicationInfo.flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) == 0;
    }

    static boolean enabled(Context c) {
        if (Canal.PLAY || !PACKAGE.equals(c.getPackageName())) return false;
        try {
            return signedRelease(c.getPackageManager().getPackageInfo(PACKAGE, android.content.pm.PackageManager.GET_SIGNATURES));
        } catch (Exception e) {
            return false;
        }
    }

    public static class Release {
        public String source;
        String digest;
        public String version;   // "2.8.0"
        public String notes = "";
        public String pageUrl = RELEASES_URL;
        public String apkUrl;
    }

    public interface Listener { void onResult(Release newer, String error); }

    static String lastError = "";
    /** Resultado de cada fuente en la última búsqueda (para mostrarlo en Acerca de). */
    static String lastReport = "";

    static String shortErr(Throwable e) {
        String m = String.valueOf(e);
        if (m.contains("SSL") || m.contains("andshake")) return "cifrado no compatible";
        if (m.contains("UnknownHost")) return "sin internet";
        if (m.contains("imeout")) return "tiempo agotado";
        if (m.contains("HTTP ")) return m.substring(m.indexOf("HTTP "));
        return "error de red";
    }

    public static String donateUrl(Context c) {
        String u = c.getSharedPreferences("launcher", 0).getString("donate_url", "");
        return trustedDonate(u) ? u : DONATE_DEFAULT;
    }

    public static String currentVersion(Context c) {
        try { return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName; }
        catch (Throwable e) { return "0"; }
    }

    /**
     * true si la app se instaló desde una tienda tipo F-Droid (F-Droid, IzzyOnDroid con Droid-ify, Neo Store…).
     * En ese caso las actualizaciones las entrega esa tienda, y bajarlas de GitHub es opcional (opt-in),
     * como piden las reglas de IzzyOnDroid y F-Droid.
     */
    public static boolean fromFdroid(Context c) {
        String i = installer(c);
        if (i == null) return false;
        i = i.toLowerCase(java.util.Locale.US);
        return i.contains("fdroid") || i.contains("droidify") || i.contains("neostore") || i.contains("foxydroid") || i.contains("izzy");
    }

    static String installer(Context c) {
        try { return c.getPackageManager().getInstallerPackageName(c.getPackageName()); } catch (Throwable e) { return null; }
    }

    /** Nombre de la tienda para mostrarlo (por ejemplo «F-Droid / IzzyOnDroid»). */
    public static String storeName(Context c) {
        String i = installer(c);
        if (i == null) return "tu tienda de apps";
        if (i.contains("droidify")) return "Droid-ify";
        if (i.contains("neostore") || i.contains("machiav3lli")) return "Neo Store";
        return "F-Droid / IzzyOnDroid";
    }

    /** Busca en segundo plano. newer = null si ya está al día. */
    public static void check(final Context ctx, final Listener l) {
        new Thread(new Runnable() {
            public void run() {
                Release r;
                try {
                    r = fromApi(new JSONObject(new String(Net.get(API, 10000), "UTF-8")));
                    r.source = "GitHub";
                } catch (Exception apiError) {
                    // GitHub's public release assets also work when the REST API is rate-limited.
                    try {
                        JSONObject o = new JSONObject(new String(Net.get(RELEASES_URL + "/download/update.json", 10000), "UTF-8"));
                        r = fromManifest(o);
                        r.source = "GitHub Releases";
                    } catch (Exception fallbackError) {
                        lastError = shortErr(apiError) + " / " + shortErr(fallbackError);
                        l.onResult(null, lastError);
                        return;
                    }
                }
                lastReport = r.source + ": " + r.version;
                SharedPreferences p = ctx.getSharedPreferences("launcher", 0);
                p.edit().putLong("upd_last", System.currentTimeMillis()).putString("upd_latest", r.version).apply();
                l.onResult(compare(r.version, currentVersion(ctx)) > 0 ? r : null, null);
            }
        }).start();
    }

    static Release fromManifest(JSONObject o) throws Exception {
        Release r = release(o.getString("version"), o.optString("notes", ""));
        if (!r.apkUrl.equals(o.getString("apk")) || !r.pageUrl.equals(o.getString("url")))
            throw new Exception("Unexpected ShiroOS release links");
        return r;
    }

    static Release fromApi(JSONObject o) throws Exception {
        String tag = o.getString("tag_name");
        if (o.getBoolean("draft") || o.getBoolean("prerelease") || !tag.startsWith("v"))
            throw new Exception("Not a stable release");
        Release r = release(tag.substring(1), o.optString("body", ""));
        JSONArray assets = o.getJSONArray("assets");
        boolean apk = false, checksum = false;
        for (int i = 0; i < assets.length(); i++) {
            JSONObject asset = assets.getJSONObject(i);
            if (!"uploaded".equals(asset.optString("state")) || asset.optLong("size") <= 0) continue;
            String url = asset.optString("browser_download_url");
            if (r.apkUrl.equals(url)) {
                apk = true;
                r.digest = asset.isNull("digest") ? null : asset.getString("digest");
            }
            if ((r.apkUrl + ".sha256").equals(url)) checksum = true;
        }
        if (!apk || !checksum) throw new Exception("Incomplete ShiroOS release");
        return r;
    }

    static Release release(String version, String notes) throws Exception {
        if (!version.matches("\\d{1,4}\\.\\d{1,4}\\.\\d{1,4}")) throw new Exception("Invalid version");
        Release r = new Release();
        r.version = version;
        r.notes = notes;
        links(r);
        return r;
    }

    static void links(Release r) {
        r.pageUrl = REPO_URL + "/releases/tag/v" + r.version;
        r.apkUrl = APK_PREFIX + r.version + "/ShiroOS-" + r.version + ".apk";
    }

    static boolean matches(Release r, byte[] data, String checksum) throws Exception {
        String hash = sha256(data);
        return (hash + "  ShiroOS-" + r.version + ".apk").equals(checksum.trim())
                && (r.digest == null || r.digest.isEmpty() || ("sha256:" + hash).equals(r.digest));
    }

    static boolean trustedDonate(String u) {
        return u != null && (u.startsWith("https://ko-fi.com/") || u.startsWith("https://github.com/sponsors/")
                || u.startsWith("https://www.paypal.com/") || u.startsWith(REPO_URL));
    }

    static String clean(String tag) {
        String t = tag.trim();
        while (t.length() > 0 && !Character.isDigit(t.charAt(0))) t = t.substring(1);
        return t;
    }

    /** Compara "2.10.1" con "2.9": >0 si a es más nueva. */
    public static int compare(String a, String b) {
        String[] x = clean(a).split("[^0-9]+"), y = clean(b).split("[^0-9]+");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length && x[i].length() > 0 ? Integer.parseInt(x[i]) : 0;
            int q = i < y.length && y[i].length() > 0 ? Integer.parseInt(y[i]) : 0;
            if (p != q) return p > q ? 1 : -1;
        }
        return 0;
    }

    /** Notas de la versión sin marcas de Markdown, para mostrarlas en pantalla. */
    /**
     * Notas en el idioma de la pantalla. changelogs/X.md trae primero el español y después secciones que empiezan con
     * una línea «[](#lang-en)», «[](#lang-pt)»…: un enlace vacío que GitHub no muestra y que {@link #plain} de las
     * versiones anteriores convierte en una línea en blanco (así a ellas les salen las dos, sin marcas raras). Sin
     * sección para el idioma elegido, en inglés; en español, la primera. Se quita lo que va después de una línea «---»
     * (las instrucciones de instalación del Release: el aviso ya descarga e instala).
     */
    public static String localNotes(String md) {
        if (md == null) return "";
        java.util.Map<String, StringBuilder> secs = new java.util.LinkedHashMap<String, StringBuilder>();
        String cur = "es";
        secs.put(cur, new StringBuilder());
        boolean cut = false;
        for (String line : md.replace("\r", "").split("\n")) {
            java.util.regex.Matcher m = LANG_MARK.matcher(line);
            if (m.matches()) {
                cur = m.group(1).toLowerCase(java.util.Locale.US);
                if (!secs.containsKey(cur)) secs.put(cur, new StringBuilder());
                cut = false;
                continue;
            }
            if (line.trim().equals("---")) cut = true;
            if (!cut) secs.get(cur).append(line).append('\n');
        }
        String lang = I18n.lang != null ? I18n.lang : "es";
        StringBuilder pick = secs.get(lang);
        if ((pick == null || pick.toString().trim().length() == 0) && !"es".equals(lang)) pick = secs.get("en");
        if (pick == null || pick.toString().trim().length() == 0) pick = secs.get("es");
        return pick.toString().trim();
    }

    private static final java.util.regex.Pattern LANG_MARK =
        java.util.regex.Pattern.compile("^\\s*\\[\\]\\(#lang-([a-zA-Z]{2})\\)\\s*$");

    public static String plain(String md) {
        if (md == null) return "";
        StringBuilder b = new StringBuilder();
        for (String line : md.replace("\r", "").split("\n")) {
            String t = line.replaceAll("^#+\\s*", "").replaceAll("\\*\\*|__|`", "")
                    .replaceAll("!\\[[^\\]]*\\]\\([^)]*\\)", "").replaceAll("\\[([^\\]]*)\\]\\([^)]*\\)", "$1");
            if (t.trim().startsWith("- ") || t.trim().startsWith("* ")) t = "• " + t.trim().substring(2);
            b.append(t).append('\n');
        }
        return b.toString().trim();
    }
}
