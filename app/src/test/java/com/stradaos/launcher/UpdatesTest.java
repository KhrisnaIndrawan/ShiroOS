package com.stradaos.launcher;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import static org.junit.Assert.*;

public class UpdatesTest {
    private static final String APK = "https://github.com/KhrisnaIndrawan/ShiroOS/releases/download/v2.53.1/ShiroOS-2.53.1.apk";

    private JSONObject asset(String url) throws Exception {
        return new JSONObject().put("browser_download_url", url).put("state", "uploaded").put("size", 50);
    }

    private JSONObject release() throws Exception {
        return new JSONObject().put("draft", false).put("prerelease", false).put("tag_name", "v2.53.1")
                .put("assets", new JSONArray().put(asset(APK + ".sha256")).put(asset(APK)));
    }

    @Test public void stableReleaseWithBothAssets() throws Exception {
        Updates.Release r = Updates.fromApi(release());
        assertEquals(APK, r.apkUrl);
        assertEquals("2.53.1", r.version);
        assertTrue(Updates.compare("2.53.10", "2.53.9") > 0);
        assertEquals(0, Updates.compare(r.version, "2.53.1"));
        assertTrue(Updates.compare("2.53.0", r.version) < 0);
    }

    @Test public void fallbackUsesTheSameVersionAndRepository() throws Exception {
        JSONObject o = new JSONObject().put("version", "2.53.1").put("apk", APK)
                .put("url", "https://github.com/KhrisnaIndrawan/ShiroOS/releases/tag/v2.53.1");
        assertEquals(APK, Updates.fromManifest(o).apkUrl);
        assertThrows(Exception.class, () -> Updates.fromManifest(o.put("apk", APK.replace("ShiroOS", "other"))));
        assertThrows(Exception.class, () -> Updates.fromManifest(o.put("apk", APK).put("version", "2.53.2")));
    }

    @Test public void rejectMissingOrUntrustedAssets() throws Exception {
        assertThrows(Exception.class, () -> Updates.fromApi(release().put("assets", new JSONArray().put(asset(APK)))));
        for (String url : new String[]{APK.replace("KhrisnaIndrawan", "other"), APK.replace("2.53.1", "2.53.2"), APK.replace("https:", "http:")}) {
            JSONObject o = release();
            o.getJSONArray("assets").put(1, asset(url));
            assertThrows(Exception.class, () -> Updates.fromApi(o));
        }
    }

    @Test public void rejectUnpublishedAndMalformedVersions() throws Exception {
        for (String key : new String[]{"draft", "prerelease"})
            assertThrows(Exception.class, () -> Updates.fromApi(release().put(key, true)));
        for (String v : new String[]{"2.53.1-beta", "../2.53.1", "2.53", "9999999999999.1.1"})
            assertThrows(Exception.class, () -> Updates.release(v, ""));
    }

    @Test public void checksumMustMatchContentsNameAndGithubDigest() throws Exception {
        byte[] bytes = "abc".getBytes("UTF-8");
        String sha = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";
        String sum = sha + "  ShiroOS-2.53.1.apk\n";
        Updates.Release r = Updates.fromApi(release());
        assertTrue(Updates.matches(r, bytes, sum));
        r.digest = "sha256:" + sha;
        assertTrue(Updates.matches(r, bytes, sum));
        assertFalse(Updates.matches(r, new byte[0], sum));
        assertFalse(Updates.matches(r, bytes, sum.replace("ShiroOS", "other")));
        r.digest = "sha256:incorrect";
        assertFalse(Updates.matches(r, bytes, sum));
    }
}
