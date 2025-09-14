package com.example.protectionstones.service;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.util.Optional;

public class EconomyService {
	private final Economy economy;

	public EconomyService() {
		RegisteredServiceProvider<Economy> rsp = Bukkit.getServicesManager().getRegistration(Economy.class);
		this.economy = rsp != null ? rsp.getProvider() : null;
	}

	public boolean isEnabled() { return economy != null; }

	public boolean withdraw(OfflinePlayer player, double amount) {
		if (economy == null || amount <= 0) return true;
		return economy.withdrawPlayer(player, amount).transactionSuccess();
	}

	public Optional<Double> getBalance(OfflinePlayer player) {
		if (economy == null) return Optional.empty();
		return Optional.of(economy.getBalance(player));
	}
}
