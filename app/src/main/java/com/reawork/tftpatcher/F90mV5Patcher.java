package com.reawork.tftpatcher;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Locale;

/**
 * Parameterized V5.4 firmware builder for Ninebot F90M DIS v2.5.11 (Steeldust_DIS_F).
 *
 * <p>Uses the audited V5.4 encrypted base image ({@code F90M_DIS_v2_5_11_speed_v5_4.bin}) and patches
 * only dedicated single-purpose literal slots after decrypting with {@link NinebotTea}:
 * <ul>
 *   <li>{@code 0x080030FC} ({@code u16}): Nitro enter current (0.01 A/LSB)</li>
 *   <li>{@code 0x080030FE} ({@code u16}): Nitro exit current (80% of enter)</li>
 *   <li>{@code 0x0801B018} ({@code u32}): ESS deceleration threshold ({@code decel_ms2 * 720})</li>
 *   <li>{@code 0x0801B01C} ({@code u32}): ESS minimum entry speed ({@code min_kmh * 500})</li>
 * </ul>
 * Shared literal pool entries ({@code 0x0801B000}, {@code 0x0801B004}, {@code 0x0801B014}) are never touched.
 */
final class F90mV5Patcher {
    enum Mode {
        SPEED_ONLY,
        V5_4_SUITE
    }

    static final String SPEED_ASSET = "F90M_DIS_v2_5_11_speed.bin";
    static final String SPEED_ENCRYPTED_SHA256 =
            "a55c25797249abb41282b1095c1d096d46562d8d8e8e663c3e4d99c56ea9a12c";

    static final String V54_ASSET = "F90M_DIS_v2_5_11_speed_v5_4.bin";
    static final String V54_ENCRYPTED_SHA256 =
            "361467c5eb17f18b869082691f3eddb99138feb5a766112656200913a290b6d5";
    static final String V54_PLAINTEXT_SHA256 =
            "676e1c1de6dc4c0a7439a34bac51c9c48dd4d5f2e25ac1daa7ca553328aa28b1";

    static final int ENCRYPTED_SIZE = 103_688;
    static final int PLAINTEXT_SIZE = 103_684;
    static final int FLASH_BASE = 0x08003000;

    static final int OFF_NITRO_ENTER = 0x000FC; // 0x080030FC (u16 LE)
    static final int OFF_NITRO_EXIT = 0x000FE;  // 0x080030FE (u16 LE)
    static final int OFF_ESS_DECEL = 0x18018;   // 0x0801B018 (u32 LE)
    static final int OFF_ESS_MIN_SPD = 0x1801C; // 0x0801B01C (u32 LE)

    private static final int BASELINE_NITRO_ENTER_RAW = 3500;
    private static final int BASELINE_NITRO_EXIT_RAW = 2800;
    private static final int BASELINE_ESS_DECEL_HALF = 3240;    // 4.5 m/s^2 (16.2 km/h/s)
    private static final int BASELINE_ESS_MIN_SPD_HALF = 7500;  // 15 km/h
    private static final int DISABLED_NITRO_RAW = 32_767;
    private static final int DISABLED_ESS_MIN_SPD_HALF = 0x00010000;

    static final int DEFAULT_NITRO_ENTER_AMPS = 35;
    static final int UI_MIN_NITRO_AMPS = 10;
    static final int UI_MAX_NITRO_AMPS = 80;
    static final int NITRO_EXIT_PERCENT = 80;

    static final int DEFAULT_ESS_DECEL_TENTHS_MS2 = 23; // 2.3 m/s^2 = 8.28 km/h/s
    static final int UI_MIN_ESS_DECEL_TENTHS_MS2 = 15;  // 1.5 m/s^2 = 5.40 km/h/s
    static final int UI_MAX_ESS_DECEL_TENTHS_MS2 = 45;  // 4.5 m/s^2 = 16.20 km/h/s

    static final int DEFAULT_ESS_MIN_SPEED_KMH = 15;
    static final int UI_MIN_ESS_SPEED_KMH = 10;
    static final int UI_MAX_ESS_SPEED_KMH = 30;

    static final class Options {
        final Mode mode;
        final boolean nitroEnabled;
        final int nitroEnterAmps;
        final boolean essEnabled;
        final int essDecelTenthsMs2;
        final int essMinSpeedKmh;

        Options(
                Mode mode,
                boolean nitroEnabled,
                int nitroEnterAmps,
                boolean essEnabled,
                int essDecelTenthsMs2,
                int essMinSpeedKmh
        ) {
            if (mode == null) {
                throw new IllegalArgumentException("Mode is required");
            }
            if (nitroEnterAmps < UI_MIN_NITRO_AMPS || nitroEnterAmps > UI_MAX_NITRO_AMPS) {
                throw new IllegalArgumentException("触发电流超出范围: " + nitroEnterAmps);
            }
            if (essDecelTenthsMs2 < UI_MIN_ESS_DECEL_TENTHS_MS2
                    || essDecelTenthsMs2 > UI_MAX_ESS_DECEL_TENTHS_MS2) {
                throw new IllegalArgumentException("ESS 减速度阈值超出范围: " + essDecelTenthsMs2);
            }
            if (essMinSpeedKmh < UI_MIN_ESS_SPEED_KMH || essMinSpeedKmh > UI_MAX_ESS_SPEED_KMH) {
                throw new IllegalArgumentException("ESS 最低车速超出范围: " + essMinSpeedKmh);
            }
            this.mode = mode;
            this.nitroEnabled = nitroEnabled;
            this.nitroEnterAmps = nitroEnterAmps;
            this.essEnabled = essEnabled;
            this.essDecelTenthsMs2 = essDecelTenthsMs2;
            this.essMinSpeedKmh = essMinSpeedKmh;
        }

        static Options defaultV54() {
            return new Options(
                    Mode.V5_4_SUITE,
                    true,
                    DEFAULT_NITRO_ENTER_AMPS,
                    true,
                    DEFAULT_ESS_DECEL_TENTHS_MS2,
                    DEFAULT_ESS_MIN_SPEED_KMH
            );
        }

        String assetName() {
            return mode == Mode.SPEED_ONLY ? SPEED_ASSET : V54_ASSET;
        }

        int nitroEnterRaw() {
            return nitroEnabled ? nitroEnterAmps * 100 : DISABLED_NITRO_RAW;
        }

        int nitroExitRaw() {
            return nitroEnabled ? nitroEnterAmps * NITRO_EXIT_PERCENT : DISABLED_NITRO_RAW;
        }

        int essDecelHalf() {
            return essDecelTenthsMs2 * 72;
        }

        int essMinSpeedHalf() {
            return essEnabled ? essMinSpeedKmh * 500 : DISABLED_ESS_MIN_SPD_HALF;
        }

        String nitroExitLabel() {
            int raw = nitroExitRaw();
            int tenths = raw % 100 / 10;
            return raw / 100 + (tenths == 0 ? "" : "." + tenths) + " A";
        }

        String essDecelMs2Label() {
            return String.format(Locale.US, "%.1f m/s²", essDecelTenthsMs2 / 10.0);
        }

        String essDecelKmhsLabel() {
            return String.format(Locale.US, "%.2f km/h/s", essDecelTenthsMs2 * 0.36);
        }

        String shortLabel() {
            if (mode == Mode.SPEED_ONLY) {
                return "F90M 仅表显解锁";
            }
            return "F90M V5.4 · "
                    + (nitroEnabled ? "氮气" + nitroEnterAmps + "A" : "无氮气")
                    + " · "
                    + (essEnabled ? "ESS " + String.format(Locale.US, "%.1f", essDecelTenthsMs2 / 10.0) : "无ESS");
        }

        String summary() {
            if (mode == Mode.SPEED_ONLY) {
                return "模式：仅表显解锁（原厂基础解速包，无 V5.4 增强）";
            }
            String nitroLine = nitroEnabled
                    ? "氮气紫闪：开启（" + nitroEnterAmps + " A 触发 / " + nitroExitLabel() + " 退出）"
                    : "氮气紫闪：关闭（阈值锁定 327.67 A）";
            String essLine = essEnabled
                    ? "ESS 急刹：" + essDecelMs2Label() + "（" + essDecelKmhsLabel()
                    + "），最低生效车速 " + essMinSpeedKmh + " km/h"
                    : "ESS 急刹：关闭（最低车速抬高至禁入）";
            return nitroLine + "\n" + essLine + "\n表显 25 回锁：停稳 < 0.5 km/h 时左转 + '+' 长按 2 秒（1/2/3 声反馈）";
        }
    }

    static final class Result {
        final byte[] encrypted;
        final byte[] plaintext;
        final int iapCrc;
        final String encryptedSha256;
        final String plaintextSha256;
        final Options options;

        Result(
                byte[] encrypted,
                byte[] plaintext,
                int iapCrc,
                String encryptedSha256,
                String plaintextSha256,
                Options options
        ) {
            this.encrypted = encrypted;
            this.plaintext = plaintext;
            this.iapCrc = iapCrc;
            this.encryptedSha256 = encryptedSha256;
            this.plaintextSha256 = plaintextSha256;
            this.options = options;
        }
    }

    private F90mV5Patcher() {
    }

    static int calculateIapCrc(byte[] encrypted) {
        if (encrypted == null) {
            throw new IllegalArgumentException("Encrypted firmware is null");
        }
        int sum = 0;
        for (byte value : encrypted) {
            sum += value & 0xFF;
        }
        return ~sum;
    }

    static Result build(byte[] assetBytes, Options options) {
        if (options == null) {
            throw new IllegalArgumentException("Options required");
        }
        if (assetBytes == null || assetBytes.length != ENCRYPTED_SIZE) {
            throw new IllegalArgumentException(
                    "Expected " + ENCRYPTED_SIZE + " encrypted bytes, got "
                            + (assetBytes == null ? -1 : assetBytes.length)
            );
        }
        String assetSha = sha256Hex(assetBytes);
        NinebotTea tea = new NinebotTea();
        if (options.mode == Mode.SPEED_ONLY) {
            if (!SPEED_ENCRYPTED_SHA256.equalsIgnoreCase(assetSha)) {
                throw new IllegalArgumentException("Base F90M speed SHA-256 mismatch: " + assetSha);
            }
            byte[] plain = tea.decrypt(assetBytes);
            verifyPlainStructure(plain);
            return new Result(
                    assetBytes.clone(),
                    plain,
                    calculateIapCrc(assetBytes),
                    assetSha,
                    sha256Hex(plain),
                    options
            );
        }

        if (!V54_ENCRYPTED_SHA256.equalsIgnoreCase(assetSha)) {
            throw new IllegalArgumentException("Base F90M V5.4 SHA-256 mismatch: " + assetSha);
        }
        byte[] plain = tea.decrypt(assetBytes);
        if (plain.length != PLAINTEXT_SIZE) {
            throw new IllegalStateException("Unexpected V5.4 plaintext length: " + plain.length);
        }
        String plainSha = sha256Hex(plain);
        if (!V54_PLAINTEXT_SHA256.equalsIgnoreCase(plainSha)) {
            throw new IllegalStateException("Base F90M V5.4 plaintext SHA-256 mismatch: " + plainSha);
        }
        verifyPlainStructure(plain);

        ByteBuffer bb = ByteBuffer.wrap(plain).order(ByteOrder.LITTLE_ENDIAN);
        int baseEnter = bb.getShort(OFF_NITRO_ENTER) & 0xFFFF;
        int baseExit = bb.getShort(OFF_NITRO_EXIT) & 0xFFFF;
        int baseDecel = bb.getInt(OFF_ESS_DECEL);
        int baseMinSpd = bb.getInt(OFF_ESS_MIN_SPD);
        if (baseEnter != BASELINE_NITRO_ENTER_RAW
                || baseExit != BASELINE_NITRO_EXIT_RAW
                || baseDecel != BASELINE_ESS_DECEL_HALF
                || baseMinSpd != BASELINE_ESS_MIN_SPD_HALF) {
            throw new IllegalStateException("Unexpected V5.4 baseline literal values");
        }

        bb.putShort(OFF_NITRO_ENTER, (short) options.nitroEnterRaw());
        bb.putShort(OFF_NITRO_EXIT, (short) options.nitroExitRaw());
        bb.putInt(OFF_ESS_DECEL, options.essDecelHalf());
        bb.putInt(OFF_ESS_MIN_SPD, options.essMinSpeedHalf());

        byte[] encrypted = tea.encrypt(plain);
        if (encrypted.length != ENCRYPTED_SIZE) {
            throw new IllegalStateException("Unexpected encrypted length: " + encrypted.length);
        }
        if (!Arrays.equals(tea.decrypt(encrypted), plain)) {
            throw new IllegalStateException("NinebotTEA round-trip verification failed");
        }
        return new Result(
                encrypted,
                plain,
                calculateIapCrc(encrypted),
                sha256Hex(encrypted),
                sha256Hex(plain),
                options
        );
    }

    private static void verifyPlainStructure(byte[] plain) {
        if (plain.length != PLAINTEXT_SIZE) {
            throw new IllegalStateException("Unexpected plaintext length: " + plain.length);
        }
        String tag = new String(plain, 0x100, 16, StandardCharsets.US_ASCII);
        if (!"Steeldust_DIS_F\0".equals(tag)) {
            throw new IllegalStateException("Firmware tag +0x0100 corrupted");
        }
        int sp = ByteBuffer.wrap(plain, 0, 4).order(ByteOrder.LITTLE_ENDIAN).getInt();
        if ((sp & 0x2FFE0000) != 0x20000000) {
            throw new IllegalStateException("Initial SP out of SRAM range: 0x" + Integer.toHexString(sp));
        }
    }

    static String sha256Hex(byte[] data) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(data);
            StringBuilder b = new StringBuilder(digest.length * 2);
            for (byte value : digest) {
                b.append(String.format(Locale.US, "%02x", value & 0xFF));
            }
            return b.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
