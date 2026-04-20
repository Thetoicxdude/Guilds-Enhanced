/*
 * MIT License
 *
 * Copyright (c) 2023 Glare
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package me.glaremasters.guilds.tasks;

import ch.jalu.configme.SettingsManager;
import me.glaremasters.guilds.Guilds;
import me.glaremasters.guilds.api.events.GuildTaxCollectEvent;
import me.glaremasters.guilds.configuration.sections.TaxSettings;
import me.glaremasters.guilds.guild.Guild;
import me.glaremasters.guilds.guild.GuildHandler;
import me.glaremasters.guilds.guild.GuildMember;
import me.glaremasters.guilds.messages.Messages;
import me.glaremasters.guilds.utils.EconomyUtils;
import me.glaremasters.guilds.utils.LoggingUtils;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.concurrent.TimeUnit;

/**
 * A scheduled task that handles periodic tax collection for guilds.
 * Supports both Membership Tax (fixed/percentage) and Wealth Tax (threshold-based).
 * Runs asynchronously to avoid blocking the main server thread.
 */
public class GuildTaxTask extends BukkitRunnable {

    private final Guilds guilds;
    private final GuildHandler guildHandler;
    private final SettingsManager settingsManager;
    private final Economy economy;

    private static final long DAILY_MILLIS = TimeUnit.DAYS.toMillis(1);
    private static final long WEEKLY_MILLIS = TimeUnit.DAYS.toMillis(7);

    public GuildTaxTask(Guilds guilds, GuildHandler guildHandler, SettingsManager settingsManager, Economy economy) {
        this.guilds = guilds;
        this.guildHandler = guildHandler;
        this.settingsManager = settingsManager;
        this.economy = economy;
    }

    @Override
    public void run() {
        if (guildHandler.isMigrating()) {
            return;
        }

        final boolean membershipEnabled = settingsManager.getProperty(TaxSettings.MEMBERSHIP_ENABLED);
        final boolean wealthEnabled = settingsManager.getProperty(TaxSettings.WEALTH_ENABLED);

        if (membershipEnabled) {
            collectMembershipTax();
        }

        if (wealthEnabled) {
            collectWealthTax();
        }
    }

    /**
     * Collects membership tax from all guilds that have tax enabled.
     * Only collects when the configured period (DAILY/WEEKLY) has elapsed since last collection.
     */
    private void collectMembershipTax() {
        final long currentTime = System.currentTimeMillis();
        final double serverMinBalance = settingsManager.getProperty(TaxSettings.MEMBERSHIP_MIN_BALANCE);
        final boolean notify = settingsManager.getProperty(TaxSettings.MEMBERSHIP_NOTIFY);

        for (final Guild guild : guildHandler.getGuilds().values()) {
            if (!guild.isTaxEnabled() || guild.getTaxRate() <= 0) {
                continue;
            }

            // Determine the period in milliseconds
            final long periodMillis = guild.getTaxPeriod().equalsIgnoreCase("WEEKLY") ? WEEKLY_MILLIS : DAILY_MILLIS;

            // Check if enough time has passed since last collection
            if (guild.getLastTaxCollection() > 0 && (currentTime - guild.getLastTaxCollection()) < periodMillis) {
                continue;
            }

            // Use the higher minimum balance (server-wide vs guild setting)
            final double minBalance = Math.max(serverMinBalance, guild.getTaxMinBalance());

            int membersPaid = 0;
            int membersUnpaid = 0;
            double totalCollected = 0;

            for (final GuildMember member : guild.getMembers()) {
                // Skip the guild master from being taxed
                if (member.getUuid().equals(guild.getGuildMaster().getUuid())) {
                    continue;
                }

                final OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(member.getUuid());
                final double playerBalance = economy.getBalance(offlinePlayer);

                // Check if the player has enough balance to be taxed
                if (playerBalance < minBalance) {
                    membersUnpaid++;
                    // Notify online player that they were skipped
                    if (notify && offlinePlayer.isOnline()) {
                        final Player onlinePlayer = offlinePlayer.getPlayer();
                        if (onlinePlayer != null) {
                            Bukkit.getScheduler().runTask(guilds, () ->
                                guilds.getCommandManager().getCommandIssuer(onlinePlayer)
                                    .sendInfo(Messages.TAX__NOT_ENOUGH_MONEY));
                        }
                    }
                    continue;
                }

                // Calculate tax amount
                double taxAmount;
                if (guild.getTaxType().equalsIgnoreCase("FIXED")) {
                    taxAmount = guild.getTaxRate();
                } else {
                    // PERCENTAGE
                    taxAmount = playerBalance * (guild.getTaxRate() / 100.0);
                }

                // Ensure we don't take more than the player has (after min balance consideration)
                final double maxTakeable = playerBalance - minBalance;
                if (taxAmount > maxTakeable) {
                    taxAmount = maxTakeable;
                }

                if (taxAmount <= 0) {
                    membersUnpaid++;
                    continue;
                }

                // Withdraw from player and deposit to guild bank
                final double finalTaxAmount = taxAmount;
                // Economy operations should be done on main thread for some economy plugins
                Bukkit.getScheduler().runTask(guilds, () -> {
                    economy.withdrawPlayer(offlinePlayer, finalTaxAmount);
                });

                totalCollected += taxAmount;
                membersPaid++;

                // Notify the player if they are online
                if (notify && offlinePlayer.isOnline()) {
                    final Player onlinePlayer = offlinePlayer.getPlayer();
                    if (onlinePlayer != null) {
                        final double notifyAmount = taxAmount;
                        Bukkit.getScheduler().runTask(guilds, () ->
                            guilds.getCommandManager().getCommandIssuer(onlinePlayer)
                                .sendInfo(Messages.TAX__COLLECTED,
                                    "{amount}", EconomyUtils.format(notifyAmount)));
                    }
                }
            }

            // Deposit total collected into guild bank
            if (totalCollected > 0) {
                guild.setBalance(guild.getBalance() + totalCollected);
            }

            // Update last collection time
            guild.setLastTaxCollection(currentTime);

            // Fire the tax collection event on the main thread
            final int finalPaid = membersPaid;
            final int finalUnpaid = membersUnpaid;
            final double finalTotal = totalCollected;
            Bukkit.getScheduler().runTask(guilds, () ->
                Bukkit.getPluginManager().callEvent(
                    new GuildTaxCollectEvent(guild, finalTotal, finalPaid, finalUnpaid)));

            // Send collection summary to guild chat if notify is enabled
            if (notify && totalCollected > 0) {
                final double summaryTotal = totalCollected;
                Bukkit.getScheduler().runTask(guilds, () ->
                    guild.sendMessage(guilds.getCommandManager(), Messages.TAX__COLLECTION_SUMMARY,
                        "{paid}", String.valueOf(finalPaid),
                        "{unpaid}", String.valueOf(finalUnpaid),
                        "{total}", EconomyUtils.format(summaryTotal)));
            }

            LoggingUtils.info("Guild tax collected for " + guild.getName() + ": " +
                    EconomyUtils.format(totalCollected) + " from " + membersPaid + " members (" + membersUnpaid + " skipped)");
        }
    }

    /**
     * Collects wealth tax from all guild members whose balance exceeds the configured threshold.
     * Tax is calculated on the EXCESS amount above the threshold.
     */
    private void collectWealthTax() {
        final double threshold = settingsManager.getProperty(TaxSettings.WEALTH_THRESHOLD);
        final double rate = settingsManager.getProperty(TaxSettings.WEALTH_RATE);
        final boolean depositToGuild = settingsManager.getProperty(TaxSettings.WEALTH_DEPOSIT_TO_GUILD);

        if (rate <= 0 || threshold <= 0) {
            return;
        }

        for (final Guild guild : guildHandler.getGuilds().values()) {
            for (final GuildMember member : guild.getMembers()) {
                final OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(member.getUuid());
                final double playerBalance = economy.getBalance(offlinePlayer);

                if (playerBalance <= threshold) {
                    continue;
                }

                // Calculate tax on the excess amount
                final double excessAmount = playerBalance - threshold;
                final double taxAmount = excessAmount * (rate / 100.0);

                if (taxAmount <= 0) {
                    continue;
                }

                // Withdraw from player
                Bukkit.getScheduler().runTask(guilds, () -> {
                    economy.withdrawPlayer(offlinePlayer, taxAmount);
                });

                // Deposit to guild bank if configured
                if (depositToGuild) {
                    guild.setBalance(guild.getBalance() + taxAmount);
                }

                // Notify the player if they are online
                if (offlinePlayer.isOnline()) {
                    final Player onlinePlayer = offlinePlayer.getPlayer();
                    if (onlinePlayer != null) {
                        Bukkit.getScheduler().runTask(guilds, () ->
                            guilds.getCommandManager().getCommandIssuer(onlinePlayer)
                                .sendInfo(Messages.TAX__WEALTH_COLLECTED,
                                    "{amount}", EconomyUtils.format(taxAmount),
                                    "{threshold}", EconomyUtils.format(threshold)));
                    }
                }
            }
        }
    }
}
