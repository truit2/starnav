package com.starnav.journal;

import com.google.gson.JsonArray;
import com.mojang.serialization.JsonOps;
import com.starnav.network.JournalSavePayload;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JournalDataTest {
    private static final int PAGE_LIMIT = 1024;

    private static RegistryFriendlyByteBuf buffer() {
        return new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
    }

    @Test
    void reportsProtocolBoundaries() {
        var text = buffer();
        var count = buffer();
        try {
            text.writeBoolean(true); text.writeVarInt(1); text.writeUtf("a".repeat(PAGE_LIMIT + 1));
            try {
                var decoded = JournalSavePayload.STREAM_CODEC.decode(text);
                System.out.println("save: accepted page length=" + decoded.data().pages().getFirst().length());
            } catch (DecoderException e) {
                System.out.println("save: rejected page length=" + (PAGE_LIMIT + 1));
            }
            count.writeVarInt(65);
            for (int i = 0; i < 65; i++) count.writeUtf("");
            try {
                var decoded = JournalData.STREAM_CODEC.decode(count);
                System.out.println("sync: count=65 decoded=" + decoded.pages().size() + " unreadBytes=" + count.readableBytes());
            } catch (DecoderException e) {
                System.out.println("sync: rejected count=65 before reading pages");
            }
        } finally {
            text.release(); count.release();
        }
    }

    @Test
    void normalSaveRoundTripConsumesAllBytes() {
        assertSaveRoundTrip(List.of("12+3=15", "Привет × 2", ""));
    }

    @Test
    void pageAtLimitRoundTrips() {
        assertSaveRoundTrip(List.of("界".repeat(PAGE_LIMIT)));
    }

    @Test
    void all64PagesAtLimitRoundTrip() {
        assertSaveRoundTrip(java.util.Collections.nCopies(64, "9".repeat(PAGE_LIMIT)));
    }

    private static void assertSaveRoundTrip(List<String> pages) {
        var buf = buffer();
        try {
            var expected = new JournalSavePayload(false, new JournalData(pages));
            JournalSavePayload.STREAM_CODEC.encode(buf, expected);
            assertEquals(expected, JournalSavePayload.STREAM_CODEC.decode(buf));
            assertEquals(0, buf.readableBytes());
        } finally {
            buf.release();
        }
    }

    @Test
    void saveRejectsPageOverCharacterLimit() {
        var buf = buffer();
        try {
            buf.writeBoolean(true);
            buf.writeVarInt(1);
            buf.writeUtf("a".repeat(PAGE_LIMIT + 1));
            assertThrows(DecoderException.class, () -> JournalSavePayload.STREAM_CODEC.decode(buf));
        } finally {
            buf.release();
        }
    }

    @Test
    void saveRejectsOversizeByteLengthBeforeReadingText() {
        var buf = buffer();
        try {
            buf.writeBoolean(true);
            buf.writeVarInt(1);
            buf.writeVarInt(PAGE_LIMIT * 3 + 1);
            int textStart = buf.writerIndex();
            // No text bytes: rejection must be based on the length prefix, not allocation/read.
            DecoderException error = assertThrows(DecoderException.class,
                () -> JournalSavePayload.STREAM_CODEC.decode(buf));
            assertTrue(error.getMessage().contains("maximum"), error.getMessage());
            assertEquals(textStart, buf.readerIndex());
        } finally {
            buf.release();
        }
    }

    @Test
    void saveRejectsMalformedPageCountsImmediately() {
        for (int count : new int[]{-1, 0, 65, Integer.MAX_VALUE}) {
            var buf = buffer();
            try {
                buf.writeBoolean(true);
                buf.writeVarInt(count);
                int pageStart = buf.writerIndex();
                for (int i = 0; i < 65; i++) buf.writeUtf("");
                assertThrows(DecoderException.class, () -> JournalSavePayload.STREAM_CODEC.decode(buf),
                    "count=" + count);
                assertEquals(pageStart, buf.readerIndex(), "count=" + count);
            } finally {
                buf.release();
            }
        }
    }

    @Test
    void itemSyncRejectsMalformedPageCountInsteadOfClamping() {
        var buf = buffer();
        try {
            buf.writeVarInt(65);
            int pageStart = buf.writerIndex();
            for (int i = 0; i < 65; i++) buf.writeUtf("");
            assertThrows(DecoderException.class, () -> JournalData.STREAM_CODEC.decode(buf));
            assertEquals(pageStart, buf.readerIndex());
        } finally {
            buf.release();
        }
    }

    @Test
    void oldSavedTextLoadsWithoutTruncation() {
        String oldText = "旧".repeat(PAGE_LIMIT * 4);
        JsonArray saved = new JsonArray();
        saved.add(oldText);
        JournalData loaded = JournalData.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();
        assertEquals(List.of(oldText), loaded.pages());
        assertEquals(saved, JournalData.CODEC.encodeStart(JsonOps.INSTANCE, loaded).getOrThrow());
    }

    @Test
    void oldSavedTextStillSynchronizesToClient() {
        var buf = buffer();
        try {
            var oldData = new JournalData(List.of("旧".repeat(PAGE_LIMIT * 4)));
            JournalData.STREAM_CODEC.encode(buf, oldData);
            assertEquals(oldData, JournalData.STREAM_CODEC.decode(buf));
            assertEquals(0, buf.readableBytes());
        } finally {
            buf.release();
        }
    }
}
