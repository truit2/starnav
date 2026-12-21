package com.starnav.journal;

import com.mojang.serialization.Codec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Persistent expression pages stored on each journal item. */
public record JournalData(List<String> pages) {
    public static final JournalData EMPTY = new JournalData(List.of(""));
    public static final Codec<JournalData> CODEC = Codec.STRING.listOf().xmap(JournalData::new, JournalData::pages);
    public static final StreamCodec<RegistryFriendlyByteBuf, JournalData> STREAM_CODEC = StreamCodec.of((buf, data) -> {
        buf.writeVarInt(data.pages.size());
        for (String page : data.pages) ByteBufCodecs.STRING_UTF8.encode(buf, page);
    }, buf -> {
        int size = Math.max(1, Math.min(64, buf.readVarInt()));
        List<String> pages = new ArrayList<>(size);
        for (int i = 0; i < size; i++) pages.add(ByteBufCodecs.STRING_UTF8.decode(buf));
        return new JournalData(pages);
    });
    public JournalData {
        pages = List.copyOf(pages);
        if (pages.isEmpty()) pages = List.of("");
        if (pages.size() > 64) pages = pages.subList(0, 64);
    }
    public JournalData withPage(int index, String text) {
        List<String> copy = new ArrayList<>(pages);
        while (copy.size() <= index && copy.size() < 64) copy.add("");
        if (index >= 0 && index < copy.size()) copy.set(index, text);
        return new JournalData(copy);
    }
    public JournalData addPage() {
        if (pages.size() >= 64) return this;
        List<String> copy = new ArrayList<>(pages); copy.add(""); return new JournalData(copy);
    }
}
