package cd4017be.rs_ctr2.lib.render.model;

import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.util.*;

import com.google.gson.*;

import cd4017be.rs_ctr2.lib.Lib;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.block.model.ModelBlock;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.model.ICustomModelLoader;
import net.minecraftforge.client.model.IModel;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**Loads every rs_ctr2 model json whose parent chain contains a "loader": "rs_ctr2:rcp" / "rs_ctr2:te".
 * (1.12 can't resolve such parents itself.) The chain's textures are merged child-over-parent,
 * "display" comes from the closest model defining it, "code"/"parts" from the closest one defining them.
 * @author CD4017BE (1.12 port) */
@SideOnly(Side.CLIENT)
public class RcpModelLoader implements ICustomModelLoader {

	public static final RcpModelLoader INSTANCE = new RcpModelLoader();
	private static final JsonParser PARSER = new JsonParser();
	private IResourceManager manager;
	private final HashMap<ResourceLocation, JsonObject> json = new HashMap<>();
	private final HashMap<ResourceLocation, Boolean> accepted = new HashMap<>();

	@Override
	public void onResourceManagerReload(IResourceManager rm) {
		manager = rm;
		json.clear();
		accepted.clear();
		ScriptModel.Loader.INSTANCE.reload(rm);
		TileEntityModel.invalidateCaches();
	}

	private JsonObject read(ResourceLocation loc) {
		return json.computeIfAbsent(loc, l -> {
			if (!l.getResourceDomain().equals(Lib.ID)) return null;
			ResourceLocation file = new ResourceLocation(l.getResourceDomain(), "models/" + l.getResourcePath() + ".json");
			try (IResource r = manager.getResource(file); Reader rd = new InputStreamReader(r.getInputStream())) {
				return PARSER.parse(rd).getAsJsonObject();
			} catch (Exception e) {
				return null;
			}
		});
	}

	private static ResourceLocation parent(JsonObject o) {
		if (!o.has("parent")) return null;
		String p = o.get("parent").getAsString();
		if (p.startsWith("builtin/")) return null;
		ResourceLocation rl = new ResourceLocation(p);
		return rl;
	}

	private static ResourceLocation strip(ResourceLocation loc) {
		String p = loc.getResourcePath();
		if (p.startsWith("models/")) p = p.substring(7);
		return new ResourceLocation(loc.getResourceDomain(), p);
	}

	@Override
	public boolean accepts(ResourceLocation loc) {
		if (!loc.getResourceDomain().equals(Lib.ID) || loc instanceof net.minecraft.client.renderer.block.model.ModelResourceLocation)
			return false;
		ResourceLocation l = strip(loc);
		return accepted.computeIfAbsent(l, x -> {
			for (int i = 0; i < 16 && x != null; i++) {
				JsonObject o = read(x);
				if (o == null) return false;
				if (o.has("loader")) return true;
				x = parent(o);
			}
			return false;
		});
	}

	@Override
	public IModel loadModel(ResourceLocation loc) throws Exception {
		ResourceLocation l = strip(loc);
		HashMap<String, String> textures = new HashMap<>();
		JsonObject display = null, code = null;
		String loader = null;
		boolean ao = true;
		for (ResourceLocation x = l; x != null;) {
			JsonObject o = read(x);
			if (o == null) break;
			if (o.has("textures"))
				for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("textures").entrySet())
					textures.putIfAbsent(e.getKey(), e.getValue().getAsString());
			if (display == null && o.has("display")) display = o;
			if (code == null && (o.has("code") || o.has("parts") || o.has("loader"))) code = o;
			if (loader == null && o.has("loader")) loader = o.get("loader").getAsString();
			if (o.has("ambientocclusion")) ao &= o.get("ambientocclusion").getAsBoolean();
			x = parent(o);
			if (x != null && !x.getResourceDomain().equals(Lib.ID)) {
				// vanilla parent like block/block: take its display transforms
				if (display == null) display = vanillaDisplay(x);
				break;
			}
		}
		ItemCameraTransforms cam = transforms(display);
		if ("rs_ctr2:te".equals(loader) || code != null && code.has("parts") || code != null && !code.has("code")) {
			LinkedHashMap<String, IModel> parts = new LinkedHashMap<>();
			if (code != null && code.has("parts"))
				for (Map.Entry<String, JsonElement> e : code.getAsJsonObject("parts").entrySet()) {
					JsonElement v = e.getValue();
					if (v.isJsonArray())
						parts.put(e.getKey(), new ScriptModel(
							ScriptModel.Loader.INSTANCE.compileQuads(new JsonArrayLineReader(v.getAsJsonArray()), e.getKey()),
							textures, cam, ao, true
						));
					else parts.put(e.getKey(), TileEntityModel.ref(new ResourceLocation(v.getAsString())));
				}
			return new TileEntityModel(parts, textures, cam);
		}
		JsonElement e = code.get("code");
		Reader r = e.isJsonArray() ? new JsonArrayLineReader(e.getAsJsonArray()) : new StringReader(e.getAsString());
		return new ScriptModel(ScriptModel.Loader.INSTANCE.compileQuads(r, l.toString()), textures, cam, ao, true);
	}

	private static JsonObject vanillaDisplay(ResourceLocation parent) {
		// block/block style defaults, as in vanilla models/block/block.json
		String p = parent.getResourcePath();
		if (!p.startsWith("block/")) return null;
		return PARSER.parse("{\"display\":{"
			+ "\"gui\":{\"rotation\":[30,225,0],\"translation\":[0,0,0],\"scale\":[0.625,0.625,0.625]},"
			+ "\"ground\":{\"rotation\":[0,0,0],\"translation\":[0,3,0],\"scale\":[0.25,0.25,0.25]},"
			+ "\"fixed\":{\"rotation\":[0,0,0],\"translation\":[0,0,0],\"scale\":[0.5,0.5,0.5]},"
			+ "\"thirdperson_righthand\":{\"rotation\":[75,45,0],\"translation\":[0,2.5,0],\"scale\":[0.375,0.375,0.375]},"
			+ "\"firstperson_righthand\":{\"rotation\":[0,45,0],\"translation\":[0,0,0],\"scale\":[0.40,0.40,0.40]},"
			+ "\"firstperson_lefthand\":{\"rotation\":[0,225,0],\"translation\":[0,0,0],\"scale\":[0.40,0.40,0.40]}}}"
		).getAsJsonObject();
	}

	private static ItemCameraTransforms transforms(JsonObject display) {
		if (display == null) return ItemCameraTransforms.DEFAULT;
		JsonObject o = new JsonObject();
		o.add("display", display.get("display"));
		o.add("elements", new JsonArray());
		try {
			return ModelBlock.deserialize(o.toString()).getAllTransforms();
		} catch (Exception e) {
			Lib.LOG.warn("bad display transforms", e);
			return ItemCameraTransforms.DEFAULT;
		}
	}

}
