package com.reawork.tftpatcher;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Locale;

public final class F90mV5PatcherSelfTest {
    private static final String GOLDEN_BASELINE_SHA256 =
            "361467c5eb17f18b869082691f3eddb99138feb5a766112656200913a290b6d5";
    private static final String GOLDEN_BASELINE_PLAIN_SHA256 =
            "676e1c1de6dc4c0a7439a34bac51c9c48dd4d5f2e25ac1daa7ca553328aa28b1";
    private static final int GOLDEN_BASELINE_CRC = 0xFF362490;

    private static final String GOLDEN_ESS2P8_SHA256 =
            "9d51ee3d80f0259fdc372b21615ffb05856a6316e8d3893d259932107f7db884";
    private static final String GOLDEN_ESS2P8_PLAIN_SHA256 =
            "b040d1551618d842f6ffcd671b723dcef2e94d3b011ddc6375200a26ca0e9be8";
    private static final int GOLDEN_ESS2P8_CRC = 0xFF36285D;

    private static final String GOLDEN_ESS2P3_SHA256 =
            "7effd647e8abaf395fafcb0efdb262da22d27c67437e598538f8b9a42593928f";
    private static final String GOLDEN_ESS2P3_PLAIN_SHA256 =
            "1fb09fdc4ac6738a4e92a62d306cf741898c9305aabc8f55ad605ee395d1c39a";
    private static final int GOLDEN_ESS2P3_CRC = 0xFF362577;

    private static int assertions;

    public static void main(String[] args) throws Exception {
        Path assets = assetsDir(args);
        byte[] speedAsset = readAssetChecked(assets, F90mV5Patcher.SPEED_ASSET, F90mV5Patcher.SPEED_ENCRYPTED_SHA256);
        byte[] v54Asset = readAssetChecked(assets, F90mV5Patcher.V54_ASSET, F90mV5Patcher.V54_ENCRYPTED_SHA256);

        NinebotTea tea = new NinebotTea();
        byte[] basePlain = tea.decrypt(v54Asset);
        require(GOLDEN_BASELINE_PLAIN_SHA256.equals(hex(MessageDigest.getInstance("SHA-256").digest(basePlain))),
                "V5.4 base plain SHA-256");

        // 1. Speed-only baseline passthrough
        F90mV5Patcher.Options speedOnlyOpts = new F90mV5Patcher.Options(
                F90mV5Patcher.Mode.SPEED_ONLY, false, 35, false, 23, 15);
        F90mV5Patcher.Result speedRes = F90mV5Patcher.build(speedAsset, speedOnlyOpts);
        require(Arrays.equals(speedRes.encrypted, speedAsset), "speed-only passthrough exact");
        require(speedRes.iapCrc == 0xFF35F855, "speed-only CRC");

        // 2. Golden V5.4 baseline (35 A, 4.5 m/s^2, 15 km/h) -> byte-exact match with asset
        F90mV5Patcher.Result baseRes = F90mV5Patcher.build(v54Asset, new F90mV5Patcher.Options(
                F90mV5Patcher.Mode.V5_4_SUITE, true, 35, true, 45, 15));
        require(GOLDEN_BASELINE_SHA256.equals(baseRes.encryptedSha256), "baseline OTA SHA-256");
        require(GOLDEN_BASELINE_PLAIN_SHA256.equals(baseRes.plaintextSha256), "baseline plain SHA-256");
        require(baseRes.iapCrc == GOLDEN_BASELINE_CRC, "baseline IAP CRC");
        require(Arrays.equals(baseRes.encrypted, v54Asset), "baseline round-trip byte-exact");

        // 3. Golden 2.8 m/s^2 (10.08 km/h/s) cross-check with Python artifact
        F90mV5Patcher.Result r28 = F90mV5Patcher.build(v54Asset, new F90mV5Patcher.Options(
                F90mV5Patcher.Mode.V5_4_SUITE, true, 35, true, 28, 15));
        require(GOLDEN_ESS2P8_SHA256.equals(r28.encryptedSha256), "ess2p8 OTA SHA-256");
        require(GOLDEN_ESS2P8_PLAIN_SHA256.equals(r28.plaintextSha256), "ess2p8 plain SHA-256");
        require(r28.iapCrc == GOLDEN_ESS2P8_CRC, "ess2p8 IAP CRC");

        // 4. Golden 2.3 m/s^2 (8.28 km/h/s) cross-check with Python artifact (also defaultV54())
        F90mV5Patcher.Options defOpts = F90mV5Patcher.Options.defaultV54();
        F90mV5Patcher.Result r23 = F90mV5Patcher.build(v54Asset, defOpts);
        require(GOLDEN_ESS2P3_SHA256.equals(r23.encryptedSha256), "ess2p3 OTA SHA-256");
        require(GOLDEN_ESS2P3_PLAIN_SHA256.equals(r23.plaintextSha256), "ess2p3 plain SHA-256");
        require(r23.iapCrc == GOLDEN_ESS2P3_CRC, "ess2p3 IAP CRC");
        assertDiffIsolation(basePlain, r23.plaintext);

        // 5. Toggle disables & full parameter sweep with strict diff isolation (shared literals untouched)
        F90mV5Patcher.Result disabledRes = F90mV5Patcher.build(v54Asset, new F90mV5Patcher.Options(
                F90mV5Patcher.Mode.V5_4_SUITE, false, 35, false, 23, 15));
        ByteBuffer disBb = ByteBuffer.wrap(disabledRes.plaintext).order(ByteOrder.LITTLE_ENDIAN);
        require((disBb.getShort(F90mV5Patcher.OFF_NITRO_ENTER) & 0xFFFF) == 32_767, "nitro disabled -> 32767");
        require((disBb.getShort(F90mV5Patcher.OFF_NITRO_EXIT) & 0xFFFF) == 32_767, "nitro exit disabled -> 32767");
        require(disBb.getInt(F90mV5Patcher.OFF_ESS_MIN_SPD) == 0x00010000, "ess disabled -> 0x10000");
        assertDiffIsolation(basePlain, disabledRes.plaintext);

        for (int amps = F90mV5Patcher.UI_MIN_NITRO_AMPS; amps <= F90mV5Patcher.UI_MAX_NITRO_AMPS; amps += 10) {
            for (int decel = F90mV5Patcher.UI_MIN_ESS_DECEL_TENTHS_MS2;
                 decel <= F90mV5Patcher.UI_MAX_ESS_DECEL_TENTHS_MS2; decel += 5) {
                F90mV5Patcher.Result sweep = F90mV5Patcher.build(v54Asset, new F90mV5Patcher.Options(
                        F90mV5Patcher.Mode.V5_4_SUITE, true, amps, true, decel, 20));
                assertDiffIsolation(basePlain, sweep.plaintext);
                require(Arrays.equals(tea.decrypt(sweep.encrypted), sweep.plaintext), "sweep TEA round-trip");
            }
        }

        // 6. Verify 128B F90M framing across MTUs on generated V5.4 binary
        for (int mtu : new int[]{185, 239, 240, 517}) {
            DisOtaPlan plan = new DisOtaPlan(r23.encrypted, mtu, true, "N9DF0000001234");
            require(plan.locked && !plan.fast && plan.packetCount() == 811, "V5.4 locked 128B / 811 pkts MTU=" + mtu);
        }

        // 7. Boundary & tamper rejections
        requireThrows(() -> new F90mV5Patcher.Options(F90mV5Patcher.Mode.V5_4_SUITE, true, 9, true, 23, 15));
        requireThrows(() -> new F90mV5Patcher.Options(F90mV5Patcher.Mode.V5_4_SUITE, true, 81, true, 23, 15));
        requireThrows(() -> new F90mV5Patcher.Options(F90mV5Patcher.Mode.V5_4_SUITE, true, 35, true, 14, 15));
        requireThrows(() -> new F90mV5Patcher.Options(F90mV5Patcher.Mode.V5_4_SUITE, true, 35, true, 46, 15));
        requireThrows(() -> new F90mV5Patcher.Options(F90mV5Patcher.Mode.V5_4_SUITE, true, 35, true, 23, 9));
        requireThrows(() -> new F90mV5Patcher.Options(F90mV5Patcher.Mode.V5_4_SUITE, true, 35, true, 23, 31));
        byte[] tampered = v54Asset.clone();
        tampered[200] ^= 1;
        requireThrows(() -> F90mV5Patcher.build(tampered, defOpts));

        System.out.println("F90mV5PatcherSelfTest PASS (" + assertions + " assertions)");
    }

    private static void assertDiffIsolation(byte[] basePlain, byte[] patchedPlain) {
        require(basePlain.length == patchedPlain.length, "plaintext length preserved");
        for (int i = 0; i < basePlain.length; i++) {
            if (basePlain[i] != patchedPlain[i]) {
                boolean allowed = (i >= F90mV5Patcher.OFF_NITRO_ENTER && i < F90mV5Patcher.OFF_NITRO_EXIT + 2)
                        || (i >= F90mV5Patcher.OFF_ESS_DECEL && i < F90mV5Patcher.OFF_ESS_MIN_SPD + 4);
                require(allowed, "unexpected V5.4 diff at offset 0x" + Integer.toHexString(i));
            }
        }
    }

    private static byte[] readAssetChecked(Path assets, String name, String expectedSha) throws Exception {
        Path p = assets.resolve(name);
        require(Files.isRegularFile(p), "asset exists: " + name);
        byte[] data = Files.readAllBytes(p);
        require(data.length == F90mV5Patcher.ENCRYPTED_SIZE, "asset size 103688: " + name);
        String sha = hex(MessageDigest.getInstance("SHA-256").digest(data));
        require(expectedSha.equals(sha), "asset sha256: " + name);
        return data;
    }

    private static Path assetsDir(String[] args) {
        if (args.length > 0) return Path.of(args[0]);
        Path root = Path.of(System.getProperty("user.dir"));
        Path cand = root.resolve("app/src/main/assets");
        if (Files.isDirectory(cand)) return cand;
        cand = root.resolve("src/main/assets");
        if (Files.isDirectory(cand)) return cand;
        throw new IllegalStateException("assets directory not found");
    }

    private static String hex(byte[] value) {
        StringBuilder b = new StringBuilder(value.length * 2);
        for (byte x : value) b.append(String.format(Locale.US, "%02x", x & 0xFF));
        return b.toString();
    }

    private static void require(boolean value, String label) {
        assertions++;
        if (!value) throw new AssertionError(label);
    }

    private static void requireThrows(Runnable action) {
        try {
            action.run();
            throw new AssertionError("expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            assertions++;
        }
    }
}
