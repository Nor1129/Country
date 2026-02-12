package raocountry.raocountry;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class RaoCountry extends JavaPlugin implements CommandExecutor, TabCompleter {
    private final Map<String, CountryData> countries = new HashMap<>();
    private static RaoCountry instance;
    private static CountryAPI api;

    private File configFile;
    private FileConfiguration dataConfig;

    @Override
    public void onEnable() {
        instance = this;
        api = new CountryAPI(this);

        loadConfigData();

        if (getCommand("국가") != null) {
            getCommand("국가").setExecutor(this);
            getCommand("국가").setTabCompleter(this);
        }

        getLogger().info("Dev.노아 - 국가 플러그인 활성화! ");
    }

    @Override
    public void onDisable() {
        saveConfigData();
        getLogger().info("Dev.노아 - 국가 플러그인 비활성화! ");
    }

    protected Map<String, CountryData> getCountryMap() {
        return countries;
    }

    public static CountryAPI getApi() {
        return api;
    }

    private void loadConfigData() {
        if (!getDataFolder().exists()) {
            getDataFolder().mkdirs();
        }

        configFile = new File(getDataFolder(), "countries.yml");
        if (!configFile.exists()) {
            try {
                configFile.createNewFile();
            } catch (IOException e) {
                getLogger().severe("countries.yml 파일을 생성할 수 없습니다!");
                e.printStackTrace();
            }
        }

        dataConfig = YamlConfiguration.loadConfiguration(configFile);
        countries.clear();

        if (dataConfig.contains("countries")) {
            ConfigurationSection sec = dataConfig.getConfigurationSection("countries");
            if (sec != null) {
                for (String key : sec.getKeys(false)) {
                    String rep = sec.getString(key + ".representative", "없음");
                    List<String> members = sec.getStringList(key + ".members");
                    countries.put(key, new CountryData(key, rep, members));
                }
            }
        }
    }

    private void saveConfigData() {
        dataConfig.set("countries", null);

        for (CountryData c : countries.values()) {
            dataConfig.set("countries." + c.name + ".representative", c.representative);
            dataConfig.set("countries." + c.name + ".members", c.members);
        }

        try {
            dataConfig.save(configFile);
        } catch (IOException e) {
            getLogger().severe("countries.yml 파일 저장에 실패했습니다!");
            e.printStackTrace();
        }
    }

    private boolean hasAdminPerm(CommandSender sender) {
        return sender.isOp() || sender.hasPermission("countryplugin.admin");
    }

    private boolean hasKingPerm(CommandSender sender) {
        return hasAdminPerm(sender) || sender.hasPermission("countryplugin.king");
    }

    private boolean hasUsePerm(CommandSender sender) {
        return hasKingPerm(sender) || sender.hasPermission("countryplugin.use");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendHelpInfo(sender);
            return true;
        }

        String subCommand = args[0];

        switch (subCommand) {
            case "생성":
                if (!hasAdminPerm(sender)) {
                    sender.sendMessage("§c§l[!] 권한이 없습니다.");
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage("§c/국가 생성 [국가이름]");
                    return true;
                }
                String createName = args[1];
                if (countries.containsKey(createName)) {
                    sender.sendMessage("§c§l[!] 이미 존재하는 국가입니다.");
                    return true;
                }
                countries.put(createName, new CountryData(createName, "없음", new ArrayList<>()));
                sender.sendMessage("§a§l[!] 국가 '" + createName + "'이(가) 성공적으로 생성되었습니다.");
                saveConfigData();
                break;

            case "제거":
                if (!hasAdminPerm(sender)) {
                    sender.sendMessage("§c§l[!] 권한이 없습니다.");
                    return true;
                }
                if (args.length < 2) {
                    sender.sendMessage("§c/국가 제거 [국가이름]");
                    return true;
                }
                String removeName = args[1];
                if (!countries.containsKey(removeName)) {
                    sender.sendMessage("§c§l[!] 존재하지 않는 국가입니다.");
                    return true;
                }
                countries.remove(removeName);
                sender.sendMessage("§a§l[!] 국가 '" + removeName + "'이(가) 제거되었습니다.");
                saveConfigData();
                break;

            case "목록":
                if (!hasUsePerm(sender)) {
                    sender.sendMessage("§c§l[!] 권한이 없습니다.");
                    return true;
                }
                sender.sendMessage("§e=== 생성된 국가 목록 ===");
                if (countries.isEmpty()) {
                    sender.sendMessage("§7현재 생성된 국가가 없습니다.");
                } else {
                    for (CountryData c : countries.values()) {
                        sender.sendMessage("§f- §b" + c.name + " §7(대표: §a" + c.representative + "§7) §8[인원: " + c.members.size() + "명]");
                    }
                }
                break;

            case "인원추가":
                if (!hasKingPerm(sender)) {
                    sender.sendMessage("§c§l[!] 권한이 없습니다.");
                    return true;
                }
                if (args.length < 3) {
                    sender.sendMessage("§c/국가 인원추가 [국가이름] [닉네임]");
                    return true;
                }
                String addCountry = args[1];
                String addPlayer = args[2];
                CountryData addC = countries.get(addCountry);

                if (addC == null) {
                    sender.sendMessage("§c§l[!] 존재하지 않는 국가입니다.");
                    return true;
                }

                if (!hasAdminPerm(sender)) {
                    if (!(sender instanceof Player) || !addC.representative.equals(sender.getName())) {
                        sender.sendMessage("§c§l[!] 본인이 대표인 국가의 인원만 관리할 수 있습니다.");
                        return true;
                    }
                }

                if (addC.members.contains(addPlayer)) {
                    sender.sendMessage("§c§l[!] 해당 플레이어는 이미 국가에 소속되어 있습니다.");
                    return true;
                }
                addC.members.add(addPlayer);
                sender.sendMessage("§a§l[!] " + addPlayer + "님이 " + addCountry + " 국가에 추가되었습니다.");
                saveConfigData();
                break;

            case "인원추방":
                if (!hasKingPerm(sender)) {
                    sender.sendMessage("§c§l[!] 권한이 없습니다.");
                    return true;
                }
                if (args.length < 3) {
                    sender.sendMessage("§c/국가 인원추방 [국가이름] [닉네임]");
                    return true;
                }
                String kickCountry = args[1];
                String kickPlayer = args[2];
                CountryData kickC = countries.get(kickCountry);

                if (kickC == null) {
                    sender.sendMessage("§c§l[!] 존재하지 않는 국가입니다.");
                    return true;
                }

                if (!hasAdminPerm(sender)) {
                    if (!(sender instanceof Player) || !kickC.representative.equals(sender.getName())) {
                        sender.sendMessage("§c§l[!] 본인이 대표인 국가의 인원만 관리할 수 있습니다.");
                        return true;
                    }
                }

                if (!kickC.members.contains(kickPlayer)) {
                    sender.sendMessage("§c§l[!] 해당 플레이어는 이 국가에 소속되어 있지 않습니다.");
                    return true;
                }

                if (kickPlayer.equals(kickC.representative) && !hasAdminPerm(sender)) {
                    sender.sendMessage("§c§l[!] 대표는 자기 자신을 추방할 수 없습니다. 관리자에게 문의하세요.");
                    return true;
                }

                kickC.members.remove(kickPlayer);
                if (kickC.representative.equals(kickPlayer)) {
                    kickC.representative = "없음";
                }
                sender.sendMessage("§a§l[!] " + kickPlayer + "님이 " + kickCountry + " 국가에서 추방되었습니다.");
                saveConfigData();
                break;


            case "대표설정":
                if (!hasAdminPerm(sender)) {
                    sender.sendMessage("§c§l[!] 권한이 없습니다.");
                    return true;
                }
                if (args.length < 3) {
                    sender.sendMessage("§c/국가 대표설정 [국가이름] [닉네임]");
                    return true;
                }
                String repCountry = args[1];
                String repPlayer = args[2];
                CountryData repC = countries.get(repCountry);

                if (repC == null) {
                    sender.sendMessage("§c§l[!] 존재하지 않는 국가입니다.");
                    return true;
                }

                String oldRep = repC.representative;
                if (!oldRep.equals("없음") && !oldRep.equals(repPlayer)) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "lp user " + oldRep + " permission set countryplugin.king false");
                }

                repC.representative = repPlayer;
                if (!repC.members.contains(repPlayer)) {
                    repC.members.add(repPlayer);
                }

                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "lp user " + repPlayer + " permission set countryplugin.king true");

                sender.sendMessage("§a§l[!] " + repPlayer + "님이 " + repCountry + " 국가의 대표로 설정되었습니다.");
                saveConfigData();
                break;

            case "리로드":
                if (!hasAdminPerm(sender)) {
                    sender.sendMessage("§c§l[!] 권한이 없습니다.");
                    return true;
                }
                loadConfigData();
                sender.sendMessage("§a§l[!] 국가 데이터가 파일로부터 성공적으로 리로드되었습니다.");
                break;

            default:
                sendHelpInfo(sender);
                break;
        }

        return true;
    }

    private void sendHelpInfo(CommandSender sender) {
        if (!hasUsePerm(sender)) {
            sender.sendMessage("§c명령어를 사용할 권한이 없습니다.");
            return;
        }

        sender.sendMessage("§e=== 국가 관리 명령어 ===");
        if (hasUsePerm(sender)) {
            sender.sendMessage("§f/국가 목록 §7- 생성된 국가 목록을 확인합니다.");
        }
        if (hasKingPerm(sender)) {
            sender.sendMessage("§f/국가 인원추가 [국가이름] [닉네임] §7- (대표전용) 국가에 멤버를 추가합니다.");
            sender.sendMessage("§f/국가 인원추방 [국가이름] [닉네임] §7- (대표전용) 국가에서 멤버를 추방합니다.");
        }
        if (hasAdminPerm(sender)) {
            sender.sendMessage("§f/국가 생성 [국가이름] §7- 국가를 생성합니다.");
            sender.sendMessage("§f/국가 제거 [국가이름] §7- 국가를 제거합니다.");
            sender.sendMessage("§f/국가 대표설정 [국가이름] [닉네임] §7- 국가 대표를 설정합니다.");
            sender.sendMessage("§f/국가 리로드 §7- [관리자용] 데이터를 다시 불러옵니다.");
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            List<String> subCommands = new ArrayList<>();

            if (hasUsePerm(sender)) subCommands.add("목록");
            if (hasKingPerm(sender)) {
                subCommands.add("인원추가");
                subCommands.add("인원추방");
            }
            if (hasAdminPerm(sender)) {
                subCommands.add("생성");
                subCommands.add("제거");
                subCommands.add("대표설정");
                subCommands.add("리로드");
            }

            for (String sub : subCommands) {
                if (sub.startsWith(args[0])) {
                    completions.add(sub);
                }
            }
        } else if (args.length == 2) {
            boolean canComplete = false;

            if (Arrays.asList("제거", "대표설정").contains(args[0]) && hasAdminPerm(sender)) {
                canComplete = true;
            } else if (Arrays.asList("인원추가", "인원추방").contains(args[0]) && hasKingPerm(sender)) {
                canComplete = true;
            }

            if (canComplete) {
                for (String cName : countries.keySet()) {
                    if (Arrays.asList("인원추가", "인원추방").contains(args[0]) && !hasAdminPerm(sender)) {
                        CountryData cd = countries.get(cName);
                        if (cd != null && cd.representative.equals(sender.getName())) {
                            if (cName.startsWith(args[1])) completions.add(cName);
                        }
                    } else {
                        if (cName.startsWith(args[1])) completions.add(cName);
                    }
                }
            }
        } else if (args.length == 3) {
            boolean canComplete = false;
            if (args[0].equals("대표설정") && hasAdminPerm(sender)) {
                canComplete = true;
            } else if (Arrays.asList("인원추가", "인원추방").contains(args[0]) && hasKingPerm(sender)) {
                canComplete = true;
            }

            if (canComplete) {
                return null;
            }
        }

        return completions;
    }

    public static class CountryData {
        public String name;
        public String representative;
        public List<String> members;

        public CountryData(String name, String representative, List<String> members) {
            this.name = name;
            this.representative = representative;
            this.members = members;
        }
    }
}