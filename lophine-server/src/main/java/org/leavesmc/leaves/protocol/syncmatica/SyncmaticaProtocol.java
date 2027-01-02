/*
 * This file is part of Leaves (https://github.com/LeavesMC/Leaves)
 *
 * Leaves is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Leaves is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Leaves. If not, see <https://www.gnu.org/licenses/>.
 */

package org.leavesmc.leaves.protocol.syncmatica;

import fun.bm.lophine.config.modules.function.protocol.SyncmaticaProtocolConfig;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.UUID;
import java.util.regex.Pattern;

public class SyncmaticaProtocol {

    public static final String PROTOCOL_ID = "syncmatica";
    public static final String PROTOCOL_VERSION = "leaves-syncmatica-1.1.0";
    private static final File litematicFolder = new File("." + File.separator + "syncmatics");
    private static final PlayerIdentifierProvider playerIdentifierProvider = new PlayerIdentifierProvider();
    private static final CommunicationManager communicationManager = new CommunicationManager();
    private static final FeatureSet featureSet = new FeatureSet(Arrays.asList(Feature.values()));
    private static final SyncmaticManager syncmaticManager = new SyncmaticManager();
    private static final FileStorage fileStorage = new FileStorage();
    private static final int MAX_FILENAME_LENGTH = 255;
    private static final Pattern RESERVED_NAME = Pattern.compile("(?i)(?:con|prn|aux|nul|com[0-9¹²³]|lpt[0-9¹²³])(?:\\..*)?");
    private static volatile boolean loaded = false;

    public static File getLitematicFolder() {
        return litematicFolder;
    }

    public static PlayerIdentifierProvider getPlayerIdentifierProvider() {
        return playerIdentifierProvider;
    }

    public static CommunicationManager getCommunicationManager() {
        return communicationManager;
    }

    public static FeatureSet getFeatureSet() {
        return featureSet;
    }

    public static SyncmaticManager getSyncmaticManager() {
        return syncmaticManager;
    }

    public static FileStorage getFileStorage() {
        return fileStorage;
    }

    public static synchronized void init(boolean status) {
        if (status && !loaded) {
            litematicFolder.mkdirs();
            syncmaticManager.startup();
            loaded = true;
        } else if (!status && loaded) {
            syncmaticManager.updateServerPlacement();
            loaded = false;
        }
    }

    @NotNull
    public static UUID createChecksum(final @NotNull InputStream fis) throws NoSuchAlgorithmException, IOException {
        final byte[] buffer = new byte[4096];
        final MessageDigest messageDigest = MessageDigest.getInstance("MD5");
        int numRead;

        do {
            numRead = fis.read(buffer);
            if (numRead > 0) {
                messageDigest.update(buffer, 0, numRead);
            }
        } while (numRead != -1);

        return UUID.nameUUIDFromBytes(messageDigest.digest());
    }

    @NotNull
    public static String sanitizeFileName(final @NotNull String badFileName) {
        int separator = Math.max(badFileName.lastIndexOf('/'), badFileName.lastIndexOf('\\'));
        String input = badFileName.substring(separator + 1).strip();
        StringBuilder sanitized = new StringBuilder();

        for (int offset = 0; offset < input.length(); ) {
            int codePoint = input.codePointAt(offset);
            offset += Character.charCount(codePoint);
            if (Character.isISOControl(codePoint) || Character.getType(codePoint) == Character.SURROGATE
                    || "<>:\"\\|?*/".indexOf(codePoint) >= 0) {
                codePoint = '_';
            }
            if (sanitized.length() + Character.charCount(codePoint) > MAX_FILENAME_LENGTH) {
                break;
            }
            sanitized.appendCodePoint(codePoint);
        }

        String result = sanitized.toString().stripTrailing();
        while (result.endsWith(".")) {
            result = result.substring(0, result.length() - 1).stripTrailing();
        }
        if (result.isBlank() || RESERVED_NAME.matcher(result).matches()) {
            return "_";
        }
        return result;
    }

    public static boolean isOverQuota(int sent) {
        return SyncmaticaProtocolConfig.useQuota && sent > SyncmaticaProtocolConfig.quotaLimit;
    }

    public static void backupAndReplace(final Path backup, final Path current, final Path incoming) {
        if (!Files.exists(incoming)) {
            return;
        }
        if (overwrite(backup, current, 2) && !overwrite(current, incoming, 4)) {
            overwrite(current, backup, 8);
        }
    }

    private static boolean overwrite(final Path backup, final Path current, final int tries) {
        if (!Files.exists(current)) {
            return true;
        }
        try {
            Files.deleteIfExists(backup);
            Files.move(current, backup);
        } catch (final IOException exception) {
            if (tries <= 0) {
                return false;
            }
            return overwrite(backup, current, tries - 1);
        }
        return true;
    }
}
