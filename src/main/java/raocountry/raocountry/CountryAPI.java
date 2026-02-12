package raocountry.raocountry;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class CountryAPI {

    private final RaoCountry plugin;

    public CountryAPI(RaoCountry plugin) {
        this.plugin = plugin;
    }

    public Set<String> getCountryNames() {
        return new HashSet<>(plugin.getCountryMap().keySet());
    }

    public String getRepresentative(String countryName) {
        RaoCountry.CountryData data = plugin.getCountryMap().get(countryName);
        return (data != null) ? data.representative : null;
    }

    public List<String> getMembers(String countryName) {
        RaoCountry.CountryData data = plugin.getCountryMap().get(countryName);
        return (data != null) ? new ArrayList<>(data.members) : new ArrayList<>();
    }

    public int getMemberCount(String countryName) {
        RaoCountry.CountryData data = plugin.getCountryMap().get(countryName);
        return (data != null) ? data.members.size() : 0;
    }

    public String getPlayerCountry(String playerName) {
        for (RaoCountry.CountryData data : plugin.getCountryMap().values()) {
            if (data.members.contains(playerName)) {
                return data.name;
            }
        }
        return null;
    }

    public boolean exists(String countryName) {
        return plugin.getCountryMap().containsKey(countryName);
    }
}