package moze_intel.projecte.network.packets.to_client;

import io.netty.buffer.Unpooled;
import java.util.HashMap;
import java.util.Map;
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;
import moze_intel.projecte.PECore;
import moze_intel.projecte.api.ItemInfo;
import moze_intel.projecte.emc.EMCMappingHandler;
import moze_intel.projecte.emc.components.processor.ArmorTrimProcessor;
import net.minecraft.resources.Identifier;
import moze_intel.projecte.network.packets.IPEPacket;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import moze_intel.projecte.network.PEPacketContext;
import org.jetbrains.annotations.NotNull;

public record SyncEmcPKT(Object2LongMap<ItemInfo> data, Map<Identifier, Long> trimTemplateCosts) implements IPEPacket {

	public static final CustomPacketPayload.Type<SyncEmcPKT> TYPE = new CustomPacketPayload.Type<>(PECore.rl("sync_emc"));
	private static final StreamCodec<RegistryFriendlyByteBuf, Object2LongMap<ItemInfo>> MAP_STREAM_CODEC = ByteBufCodecs.map(Object2LongOpenHashMap::new,
			ItemInfo.STREAM_CODEC,
			ByteBufCodecs.VAR_LONG
	);
	private static final StreamCodec<RegistryFriendlyByteBuf, Map<Identifier, Long>> TRIM_COSTS_STREAM_CODEC = ByteBufCodecs.map(HashMap::new,
			Identifier.STREAM_CODEC, ByteBufCodecs.VAR_LONG);
	public static final StreamCodec<RegistryFriendlyByteBuf, SyncEmcPKT> STREAM_CODEC = StreamCodec.composite(
			MAP_STREAM_CODEC, SyncEmcPKT::data,
			TRIM_COSTS_STREAM_CODEC, SyncEmcPKT::trimTemplateCosts,
			SyncEmcPKT::new);

	@NotNull
	@Override
	public CustomPacketPayload.Type<SyncEmcPKT> type() {
		return TYPE;
	}

	@Override
	public void handle(PEPacketContext context) {
		PECore.debugLog("Receiving EMC data from server.");
		ArmorTrimProcessor.setTemplateCosts(trimTemplateCosts);
		EMCMappingHandler.updateEmcValues(data);
	}

	public static SyncEmcPKT serializeEmcData(RegistryAccess registryAccess) {
		SyncEmcPKT data = EMCMappingHandler.createPacketData();
		//Simulate encoding the EMC packet to get an accurate size
		RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), registryAccess);
		try {
			int index = buf.writerIndex();
			SyncEmcPKT.STREAM_CODEC.encode(buf, data);
			PECore.debugLog("EMC data size: {} bytes", buf.writerIndex() - index);
		} finally {
			buf.release();
		}
		return data;
	}
}