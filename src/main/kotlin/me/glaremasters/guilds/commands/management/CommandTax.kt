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
package me.glaremasters.guilds.commands.management

import ch.jalu.configme.SettingsManager
import co.aikar.commands.BaseCommand
import co.aikar.commands.annotation.CommandAlias
import co.aikar.commands.annotation.CommandPermission
import co.aikar.commands.annotation.Conditions
import co.aikar.commands.annotation.Dependency
import co.aikar.commands.annotation.Description
import co.aikar.commands.annotation.Subcommand
import co.aikar.commands.annotation.Syntax
import me.glaremasters.guilds.Guilds
import me.glaremasters.guilds.configuration.sections.TaxSettings
import me.glaremasters.guilds.exceptions.ExpectationNotMet
import me.glaremasters.guilds.guild.Guild
import me.glaremasters.guilds.guild.GuildHandler
import me.glaremasters.guilds.messages.Messages
import me.glaremasters.guilds.utils.Constants
import me.glaremasters.guilds.utils.EconomyUtils
import org.bukkit.entity.Player
import java.text.SimpleDateFormat
import java.util.Date

@CommandAlias("%guilds")
internal class CommandTax : BaseCommand() {
    @Dependency
    lateinit var guilds: Guilds
    @Dependency
    lateinit var guildHandler: GuildHandler
    @Dependency
    lateinit var settingsManager: SettingsManager

    @Subcommand("tax info")
    @Description("{@@descriptions.tax-info}")
    @CommandPermission(Constants.TAX_PERM + "info")
    @Syntax("")
    fun info(player: Player, guild: Guild) {
        if (!settingsManager.getProperty(TaxSettings.MEMBERSHIP_ENABLED)) {
            throw ExpectationNotMet(Messages.TAX__FEATURE_DISABLED)
        }

        val status = if (guild.isTaxEnabled) "Enabled" else "Disabled"
        val symbol = if (guild.taxType.equals("PERCENTAGE", ignoreCase = true)) "%" else ""
        val lastCollection = if (guild.lastTaxCollection > 0) {
            SimpleDateFormat("yyyy-MM-dd HH:mm").format(Date(guild.lastTaxCollection))
        } else {
            "Never"
        }

        currentCommandIssuer.sendInfo(
            Messages.TAX__INFO,
            "{status}", status,
            "{rate}", EconomyUtils.format(guild.taxRate),
            "{symbol}", symbol,
            "{type}", guild.taxType,
            "{period}", guild.taxPeriod,
            "{min-balance}", EconomyUtils.format(guild.taxMinBalance),
            "{last-collection}", lastCollection
        )
    }

    @Subcommand("tax enable")
    @Description("{@@descriptions.tax-enable}")
    @CommandPermission(Constants.TAX_PERM + "enable")
    @Syntax("")
    fun enable(player: Player, @Conditions("perm:perm=MANAGE_TAX") guild: Guild) {
        if (!settingsManager.getProperty(TaxSettings.MEMBERSHIP_ENABLED)) {
            throw ExpectationNotMet(Messages.TAX__FEATURE_DISABLED)
        }

        guild.isTaxEnabled = true

        // Apply defaults if rate is 0
        if (guild.taxRate <= 0) {
            guild.taxRate = settingsManager.getProperty(TaxSettings.MEMBERSHIP_DEFAULT_RATE)
            guild.taxType = settingsManager.getProperty(TaxSettings.MEMBERSHIP_DEFAULT_TYPE)
            guild.taxPeriod = settingsManager.getProperty(TaxSettings.MEMBERSHIP_DEFAULT_PERIOD)
        }

        val symbol = if (guild.taxType.equals("PERCENTAGE", ignoreCase = true)) "%" else ""

        currentCommandIssuer.sendInfo(
            Messages.TAX__ENABLED,
            "{rate}", EconomyUtils.format(guild.taxRate),
            "{symbol}", symbol,
            "{type}", guild.taxType,
            "{period}", guild.taxPeriod
        )
    }

    @Subcommand("tax disable")
    @Description("{@@descriptions.tax-disable}")
    @CommandPermission(Constants.TAX_PERM + "disable")
    @Syntax("")
    fun disable(player: Player, @Conditions("perm:perm=MANAGE_TAX") guild: Guild) {
        if (!settingsManager.getProperty(TaxSettings.MEMBERSHIP_ENABLED)) {
            throw ExpectationNotMet(Messages.TAX__FEATURE_DISABLED)
        }

        guild.isTaxEnabled = false
        currentCommandIssuer.sendInfo(Messages.TAX__DISABLED)
    }

    @Subcommand("tax rate")
    @Description("{@@descriptions.tax-rate}")
    @CommandPermission(Constants.TAX_PERM + "rate")
    @Syntax("%amount")
    fun rate(player: Player, @Conditions("perm:perm=MANAGE_TAX") guild: Guild, amount: Double) {
        if (!settingsManager.getProperty(TaxSettings.MEMBERSHIP_ENABLED)) {
            throw ExpectationNotMet(Messages.TAX__FEATURE_DISABLED)
        }

        if (amount < 0) {
            throw ExpectationNotMet(Messages.SYNTAX__AMOUNT)
        }

        // Enforce server-wide maximum
        val maxRate: Double
        if (guild.taxType.equals("FIXED", ignoreCase = true)) {
            maxRate = settingsManager.getProperty(TaxSettings.MEMBERSHIP_MAX_FIXED_AMOUNT)
        } else {
            maxRate = settingsManager.getProperty(TaxSettings.MEMBERSHIP_MAX_RATE)
        }

        val finalAmount = amount.coerceAtMost(maxRate)
        guild.taxRate = finalAmount

        val symbol = if (guild.taxType.equals("PERCENTAGE", ignoreCase = true)) "%" else ""

        currentCommandIssuer.sendInfo(
            Messages.TAX__RATE_SET,
            "{rate}", EconomyUtils.format(finalAmount),
            "{symbol}", symbol
        )
    }

    @Subcommand("tax type")
    @Description("{@@descriptions.tax-type}")
    @CommandPermission(Constants.TAX_PERM + "type")
    @Syntax("<FIXED|PERCENTAGE>")
    fun type(player: Player, @Conditions("perm:perm=MANAGE_TAX") guild: Guild, type: String) {
        if (!settingsManager.getProperty(TaxSettings.MEMBERSHIP_ENABLED)) {
            throw ExpectationNotMet(Messages.TAX__FEATURE_DISABLED)
        }

        val upperType = type.uppercase()
        if (upperType != "FIXED" && upperType != "PERCENTAGE") {
            throw ExpectationNotMet(Messages.SYNTAX__AMOUNT)
        }

        guild.taxType = upperType
        currentCommandIssuer.sendInfo(Messages.TAX__TYPE_SET, "{type}", upperType)
    }

    @Subcommand("tax period")
    @Description("{@@descriptions.tax-period}")
    @CommandPermission(Constants.TAX_PERM + "period")
    @Syntax("<DAILY|WEEKLY>")
    fun period(player: Player, @Conditions("perm:perm=MANAGE_TAX") guild: Guild, period: String) {
        if (!settingsManager.getProperty(TaxSettings.MEMBERSHIP_ENABLED)) {
            throw ExpectationNotMet(Messages.TAX__FEATURE_DISABLED)
        }

        val upperPeriod = period.uppercase()
        if (upperPeriod != "DAILY" && upperPeriod != "WEEKLY") {
            throw ExpectationNotMet(Messages.SYNTAX__AMOUNT)
        }

        guild.taxPeriod = upperPeriod
        currentCommandIssuer.sendInfo(Messages.TAX__PERIOD_SET, "{period}", upperPeriod)
    }

    @Subcommand("tax min-balance")
    @Description("{@@descriptions.tax-min-balance}")
    @CommandPermission(Constants.TAX_PERM + "min-balance")
    @Syntax("%amount")
    fun minBalance(player: Player, @Conditions("perm:perm=MANAGE_TAX") guild: Guild, amount: Double) {
        if (!settingsManager.getProperty(TaxSettings.MEMBERSHIP_ENABLED)) {
            throw ExpectationNotMet(Messages.TAX__FEATURE_DISABLED)
        }

        if (amount < 0) {
            throw ExpectationNotMet(Messages.SYNTAX__AMOUNT)
        }

        guild.taxMinBalance = amount
        currentCommandIssuer.sendInfo(
            Messages.TAX__MIN_BALANCE_SET,
            "{amount}", EconomyUtils.format(amount)
        )
    }
}
