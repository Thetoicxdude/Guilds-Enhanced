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
package me.glaremasters.guilds.configuration.sections;

import ch.jalu.configme.Comment;
import ch.jalu.configme.SettingsHolder;
import ch.jalu.configme.properties.Property;

import static ch.jalu.configme.properties.PropertyInitializer.newProperty;

/**
 * Configuration settings for the Guild Tax system.
 * Includes both Membership Tax (periodic fixed/percentage) and Wealth Tax (balance threshold).
 */
public final class TaxSettings implements SettingsHolder {

    @Comment({"", "Guild Tax Settings", "",
            "Membership Tax: A periodic tax collected from guild members.",
            "Can be a fixed amount or a percentage of the member's balance.",
            "The collected tax is deposited directly into the guild bank."})
    public static final Property<Boolean> MEMBERSHIP_ENABLED =
            newProperty("tax.membership.enabled", true);

    @Comment("The maximum tax rate (percentage) a guild master/officer can set. This prevents abuse.")
    public static final Property<Double> MEMBERSHIP_MAX_RATE =
            newProperty("tax.membership.max-rate", 50.0);

    @Comment("The maximum fixed tax amount a guild master/officer can set.")
    public static final Property<Double> MEMBERSHIP_MAX_FIXED_AMOUNT =
            newProperty("tax.membership.max-fixed-amount", 10000.0);

    @Comment("The default tax rate for newly created guilds.")
    public static final Property<Double> MEMBERSHIP_DEFAULT_RATE =
            newProperty("tax.membership.default-rate", 5.0);

    @Comment({"The default tax type for newly created guilds.", "Options: PERCENTAGE, FIXED"})
    public static final Property<String> MEMBERSHIP_DEFAULT_TYPE =
            newProperty("tax.membership.default-type", "PERCENTAGE");

    @Comment({"The default tax period for newly created guilds.", "Options: DAILY, WEEKLY"})
    public static final Property<String> MEMBERSHIP_DEFAULT_PERIOD =
            newProperty("tax.membership.default-period", "DAILY");

    @Comment({"How often (in minutes) the server checks if tax is due for each guild.",
            "The actual collection only happens when the period (DAILY/WEEKLY) has elapsed.",
            "A lower value means more precise timing but slightly more CPU usage."})
    public static final Property<Integer> CHECK_INTERVAL_MINUTES =
            newProperty("tax.membership.check-interval-minutes", 60);

    @Comment({"The minimum balance a player must have to be taxed.",
            "If a player's balance is below this amount, they will NOT be taxed.",
            "This is a server-wide setting. Guild masters can also set a per-guild minimum.",
            "The higher value (server or guild setting) takes priority."})
    public static final Property<Double> MEMBERSHIP_MIN_BALANCE =
            newProperty("tax.membership.min-balance", 0.0);

    @Comment({"Notify guild members when tax is collected via guild chat?"})
    public static final Property<Boolean> MEMBERSHIP_NOTIFY =
            newProperty("tax.membership.notify-members", true);

    @Comment({"", "Wealth Tax Settings", "",
            "A percentage-based tax on players whose balance exceeds a certain threshold.",
            "The tax is calculated on the EXCESS amount above the threshold.",
            "Example: threshold=1000000, rate=5%, player has 1500000 -> tax = 500000 * 5% = 25000"})
    public static final Property<Boolean> WEALTH_ENABLED =
            newProperty("tax.wealth.enabled", false);

    @Comment("The balance threshold above which wealth tax applies.")
    public static final Property<Double> WEALTH_THRESHOLD =
            newProperty("tax.wealth.threshold", 1000000.0);

    @Comment("The wealth tax rate (percentage) applied to the excess amount above the threshold.")
    public static final Property<Double> WEALTH_RATE =
            newProperty("tax.wealth.rate", 5.0);

    @Comment({"Should the wealth tax be deposited into the guild bank?",
            "If false, the taxed amount is simply removed from the economy (destroyed)."})
    public static final Property<Boolean> WEALTH_DEPOSIT_TO_GUILD =
            newProperty("tax.wealth.deposit-to-guild", true);

    private TaxSettings() {
    }
}
