package com.starnav.journal;

import com.mojang.serialization.Codec;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import net.minecraft.network.RegistryFriendlyByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Persistent expression pages stored on each journal item. */
public record JournalData(List<String> pages) {
    public static final int MAX_PAGES = 64;
    // OCR input used to append indefinitely; the screen now stops whole expressions here.
    public static final int MAX_PAGE_LENGTH = 1024;
    public static final JournalData EMPTY = new JournalData(List.of(""));
    public static final Codec<JournalData> CODEC = Codec.STRING.listOf().xmap(JournalData::new, JournalData::pages);
    // Item synchronization must still carry legacy text loaded by CODEC without truncation.
    public static final StreamCodec<RegistryFriendlyByteBuf, JournalData> STREAM_CODEC = streamCodec(false);
    // Only client-to-server saves use the stricter text bound.
    public static final StreamCodec<RegistryFriendlyByteBuf, JournalData> SAVE_STREAM_CODEC = streamCodec(true);

    private static StreamCodec<RegistryFriendlyByteBuf, JournalData> streamCodec(boolean bounded) {
        return StreamCodec.of((buf, data) -> {
            if (bounded && !data.isWithinSaveLimits()) throw new EncoderException("Journal page exceeds save limit");
            buf.writeVarInt(data.pages.size());
            for (String page : data.pages) {
                if (bounded) buf.writeUtf(page, MAX_PAGE_LENGTH);
                else ByteBufCodecs.STRING_UTF8.encode(buf, page);
            }
        }, buf -> {
            int size = buf.readVarInt();
            if (size < 1 || size > MAX_PAGES) throw new DecoderException("Invalid journal page count: " + size);
            List<String> pages = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                // readUtf checks the encoded byte length before decoding/allocating a String.
                pages.add(bounded ? buf.readUtf(MAX_PAGE_LENGTH) : ByteBufCodecs.STRING_UTF8.decode(buf));
            }
            return new JournalData(pages);
        });
    }

    public boolean isWithinSaveLimits() {
        return pages.stream().allMatch(page -> page.length() <= MAX_PAGE_LENGTH);
    }
    public JournalData {
        pages = List.copyOf(pages);
        if (pages.isEmpty()) pages = List.of("");
        if (pages.size() > MAX_PAGES) pages = pages.subList(0, MAX_PAGES);
    }
    public JournalData withPage(int index, String text) {
        List<String> copy = new ArrayList<>(pages);
        while (copy.size() <= index && copy.size() < MAX_PAGES) copy.add("");
        if (index >= 0 && index < copy.size()) copy.set(index, text);
        return new JournalData(copy);
    }
    public JournalData addPage() {
        if (pages.size() >= MAX_PAGES) return this;
        List<String> copy = new ArrayList<>(pages); copy.add(""); return new JournalData(copy);
    }
}
