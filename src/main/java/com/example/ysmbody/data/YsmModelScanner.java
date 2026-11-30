package com.example.ysmbody.data;

import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public class YsmModelScanner {
    public record ModelEntry(String id, String displayName) {}

    public static List<ModelEntry> scanAvailableModels() {
        Map<String, ModelEntry> models = new LinkedHashMap<>();

        // Built-in YSM 2.6.5 models
        add(models, "default", "默认模型 (Default)");
        add(models, "1_alex", "艾莉克丝 (Alex)");
        add(models, "2_steve", "史蒂夫 (Steve)");
        add(models, "wine_fox:01_taisho_maid", "酒狐 - 大正女仆");
        add(models, "wine_fox:02_new_year", "酒狐 - 新年贺岁");
        add(models, "wine_fox:03_astronaut", "酒狐 - 宇航员");
        add(models, "wine_fox:04_kongfu", "酒狐 - 功夫少女");
        add(models, "wine_fox:05_magical", "酒狐 - 魔法少女");
        add(models, "wine_fox:06_hanfu", "酒狐 - 汉服");
        add(models, "wine_fox:07_jk", "酒狐 - JK制服");

        // Scan config/yes_steve_model/custom & auth folders
        Path ysmDir = FMLPaths.CONFIGDIR.get().resolve("yes_steve_model");
        scanFolder(models, ysmDir.resolve("custom"));
        scanFolder(models, ysmDir.resolve("auth"));

        return new ArrayList<>(models.values());
    }

    private static void scanFolder(Map<String, ModelEntry> models, Path dir) {
        if (!Files.exists(dir) || !Files.isDirectory(dir)) {
            return;
        }
        try (Stream<Path> stream = Files.list(dir)) {
            stream.forEach(path -> {
                String fileName = path.getFileName().toString();
                if (Files.isDirectory(path)) {
                    add(models, fileName, fileName);
                } else if (fileName.endsWith(".ysm") || fileName.endsWith(".zip")) {
                    String id = fileName.substring(0, fileName.lastIndexOf('.'));
                    add(models, id, id);
                }
            });
        } catch (IOException ignored) {
        }
    }

    private static void add(Map<String, ModelEntry> map, String id, String name) {
        map.putIfAbsent(id, new ModelEntry(id, name));
    }
}
