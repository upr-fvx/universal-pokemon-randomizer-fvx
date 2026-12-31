package com.uprfvx.random.settings.definitions;

import com.uprfvx.random.Version;
import com.uprfvx.random.settings.Settings;
import com.uprfvx.random.settings.SettingsManager;
import com.uprfvx.random.settings.restrictions.SettingRestriction;
import com.uprfvx.random.settings.restrictions.SimpleSettingRestriction;
import com.uprfvx.romio.romhandlers.RomHandler;
import miscutils.Pair;

import java.io.Serializable;
import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;

//TODO: StringSettingDefinition
//Possibly some other oddball ones

/**
 * A definition of a setting. Establishes its name, category, default value,
 * how to determine if it is enabled and supported,
 * the possible values and, if applicable, how to determine if values are enabled and supported.
 * @param <V> The type of value the setting holds.
 */
public abstract class SettingDefinition<V extends Serializable> {

    public abstract static class Builder<B extends Builder<B, V>, V extends Serializable> {
        // B for "Builder", V for "Value" (as in the outside class)
        protected final Settings.Name name;
        protected final Settings.Category category;
        protected final V defaultValue;
        protected SettingRestriction prerequisite;
        protected Predicate<RomHandler> supported;
        protected Function<RomHandler, V> variableDefaultValue;
        protected PreviousVersionName previousVersionName;

        protected Builder(Settings.Name name, Settings.Category category, V defaultValue) {
            this.name = name;
            this.category = category;
            this.defaultValue = defaultValue;
        }

        protected B self() {
            return (B) this;
        }

        public B prerequisite(SettingRestriction prerequisite) {
            this.prerequisite = prerequisite;
            return self();
        }

        /**
         * Alias of {@link #prerequisite(SettingRestriction) prerequisite}
         * ({@link SimpleSettingRestriction#SimpleSettingRestriction(com.uprfvx.random.settings.Settings.Name, Predicate)
         * new SimpleSettingRestriction(Settings.Name, Predicate)}).
         */
        public <V2 extends Serializable> B prerequisite(Settings.Name name, Predicate<V2> desiredState) {
            this.prerequisite = new SimpleSettingRestriction<>(name, desiredState);
            return self();
        }

        public B supported(Predicate<RomHandler> supported) {
            this.supported = supported;
            return self();
        }

        public B variableDefaultValue(Function<RomHandler, V> variableDefaultValue) {
            this.variableDefaultValue = variableDefaultValue;
            return self();
        }

        public B previousVersionName(Settings.Name name, Version lastVersionUsedIn) {
            this.previousVersionName = new PreviousVersionName(name, lastVersionUsedIn);
            return self();
        }

        public abstract SettingDefinition<V> build();
    }

    //The setting's name. Should be a unique identifier. Should be relatively human-readable.
    protected final Settings.Name name;

    //The setting's category. Should be the lowest-level category applicable (e.g. "StarterTypeRestrictions"
    //rather than "Starters" or "Starters, Statics, & Trades"
    protected final Settings.Category category;

    //The default value.
    protected final V defaultValue;

    protected final Class<? extends Serializable> type;

    //The prerequisite of other settings' states required for this setting to be applicable.
    //If the prerequisite conditions are false, this setting will be disabled and set to the default value.
    private final SettingRestriction prerequisite;

    //The conditions of the RomHandler (that is to say, the game) required for this setting to be applicable.
    //If the conditions are not met, the setting will be hidden and ignored.
    private final Predicate<RomHandler> supported;
    private Pair<RomHandler, Boolean> cachedSupport = new Pair<>(null, false);

    //A function that returns a variable default value depending on RomHandler.
    //If it returns null, defaultValue will be used.
    private final Function<RomHandler, V> variableDefaultValue;
    //TODO: Make variable default values actually work. This might be as simple as just plugging it
    //      into getDefaultValue(), but the system is quite interconnected. It would be preferable
    //      to have test cases in place for this.
    //A list of settings that disable or apply restrictions to this setting.
    //Different types of settings apply restrictions differently, so this list can only check if changes MIGHT occur,
    //not determine if they actually do occur or what those changes are.
    private final List<Settings.Name> dependentOn;

    //Whether the setting has values that are not supported by all games. If true, when a new game is associated,
    // the default value will be checked; also, when a game is associated or unassociated, listeners will be informed
    // so they can poll the values.
    private final boolean hasSupportRestrictions;

    //Names a setting which is the previous version of this setting.
    //This allows changing a setting's data type without having to change its name (by changing the old version's name).
    //It can also be used to clarify that a setting's name has changed.
    //If the setting has multiple previous versions, the named setting can also have a PreviousName.
    protected record PreviousVersionName(Settings.Name name, Version lastVersionUsedIn) { }
    private final PreviousVersionName previousVersionName;
    //(Though unlikely, it could occur that, with branching versions, a setting might have two or more previous versions
    // where one is not a previous version of the other.
    // In this case this field would need to be converted to an array or List.
    // Until and unless this actually happens, it can remain as is.)

    /**
     * Creates a new SettingDefinition.
     * @param name The setting's name.
     * @param category The category the setting falls under.
     * @param defaultValue The default value for this setting.
     * @param prerequisite Describes what states other settings must have, for this setting to be enabled. May be null.
     * @param supported If it returns true for a RomHandler, this setting is supported.
     * @param variableDefaultValue A function for a custom "default value" depending on the RomHandler.
     *                             It may return null, meaning "use the standard default value".
     *                             The function itself may also be null.
     * @param valueRestrictions
     * @param hasValueSupportRestrictions
     */
    public SettingDefinition(Settings.Name name, Settings.Category category, V defaultValue,
                             SettingRestriction prerequisite, Predicate<RomHandler> supported,
                             Function<RomHandler, V> variableDefaultValue,
                             Collection<SettingRestriction> valueRestrictions, boolean hasValueSupportRestrictions,
                             PreviousVersionName previousVersionName) {
        this.name = name;
        this.category = category;
        this.defaultValue = defaultValue;
        type = defaultValue.getClass();
        this.prerequisite = prerequisite;
        this.supported = supported;
        this.previousVersionName = previousVersionName;
        // TODO: make variableDefaultValue be used when relevant
        this.variableDefaultValue = variableDefaultValue == null ?
                _ -> defaultValue : variableDefaultValue;

        Set<Settings.Name> restrictors = new HashSet<>();
        if (valueRestrictions != null) {
            for (SettingRestriction restriction : valueRestrictions) {
                restrictors.addAll(restriction.getRelevantSettingNames());
            }
        }
        if (prerequisite != null)
        {
            restrictors.addAll(prerequisite.getRelevantSettingNames());
        }
        this.dependentOn = Collections.unmodifiableList(new ArrayList<>(restrictors));
        this.hasSupportRestrictions = hasValueSupportRestrictions;
    }

    public Settings.Name getName() {
        return name;
    }

    public Settings.Category getCategory() {
        return category;
    }

    public V getDefaultValue() {
        return defaultValue;
    }

    //TODO: on implementing, we may decide it's more convenient to load the SettingsManager ahead of time

    /**
     * Checks to see if the setting should be enabled with the current state of the SettingsManager given.
     * Does not check if the setting is supported by the game, nor if any specific values are disabled.
     * @param manager The SettingsManager to check against.
     * @return True if the setting is enabled, false otherwise.
     */
    public boolean isEnabled(SettingsManager manager) {
        if(prerequisite == null) {
            return true;
        }

        return prerequisite.test(manager);
    }

    /**
     * Checks to see if the setting is supported by the RomHandler given.
     * Does not check if specific values are supported.<br>
     * The return value is cached for the latest RomHandler used,
     * so the check will only run once.
     * @param game The game (RomHandler) to check against.
     * @return True if the setting is supported, false otherwise.
     */
    public boolean isSupported(RomHandler game) {
        if (supported == null) {
            return true;
        }

        // The primary reason for the caching is so that if a RomHandler closes the resource
        // needed for the supported predicate to work, then it can still know what the support should be
        // (granted it was checked once).
        // This *could* be considered a workaround, the truer solution being enforcing that all methods
        // used for support predicates never throw as long as the RomHandler is around.
        if (cachedSupport.getKey() == game) {
            return cachedSupport.getValue();
        } else {
            boolean support = supported.test(game);
            cachedSupport = new Pair<>(game, support);
            return support;
        }
    }

    /**
     * Checks whether the given value is EVER a valid value for this setting.
     * @param value The value to check.
     * @return True if the value is valid, false otherwise.
     */
    public abstract boolean isValueValid(V value);

    /**
     * Tests to see if the given value is enabled given the current SettingsManager state.
     * Does not check if the setting is enabled as a whole; both should be checked.
     * Not guaranteed to return false if the value is invalid; that should also be checked.
     * @param value The particular value to check.
     * @param manager The SettingsManager to test against.
     * @return True if the value is enabled, false otherwise.
     */
    public abstract boolean isValueEnabled(V value, SettingsManager manager);

    /**
     * Tests to see if the given value is supported for the given game.
     * Does not check if the setting is supported as a whole; both should be checked.
     * @param value The particular value to check.
     * @param game The RomHandler to check for support.
     * @return True if the value is supported, false otherwise.
     */
    public abstract boolean isValueSupported(V value, RomHandler game);

    /**
     * Determines if all conditions are satisfied such that the setting can be set to this value.
     * Returns false for ALL values (including the default value) if the setting is disabled or unsupported.
     * @param value The value to test.
     * @param manager The SettingsManager to test conditions against.
     * @param game The RomHandler to test support against, or null to not test support.
     * @return If the setting can be set to this value.
     */
    public boolean isValueSettable(V value, SettingsManager manager, RomHandler game) {
        // split into multiple ifs so we can insert test prints if needed
        if (!isEnabled(manager)) {
            // System.out.println("setting not enabled");
            return false;
        }
        if (game != null && !isSupported(game)) {
            // System.out.println("setting not supported");
            return false;
        }
        if (!isValueValid(value)) {
            // System.out.println("value not valid");
            return false;
        }
        if (!isValueEnabled(value, manager)) {
            // System.out.println("value not enabled");
            return false;
        }
        if (game != null && !isValueSupported(value, game)) {
            // System.out.println("value not supported");
            return false;
        }
        return true;
    }

    //TODO: compilation functions? (isSettingActive, isValueValid, isValueFullyEnabled, isValueFullySupported, etc

    /**
     * Returns a list of all settings which have states that enable/disable this setting or some of its values.
     * If there are none, returns an empty list.
     * @return An unmodifiable List containing the names of all settings which this setting is dependent on.
     */
    public List<Settings.Name> getSettingsDependentOn()
    {
        return dependentOn;
    }

    /**
     * Whether the setting has restrictions on what values are supported based on the game (RomHandler)
     * being randomized.
     * Does NOT include if the entire setting is disabled based on support. isSupported should ALWAYS be called.
     * TODO: consider if this should be changed?
     * @return True if there are any restrictions on values based on support.
     */
    public boolean hasValueSupportRestrictions()
    {
        return hasSupportRestrictions;
    }

    /**
     * Gets the type of object that this setting stores.
     * @return The Class of the setting's initial value.
     */
    public Class<? extends Serializable> getType() {
        return type;
    }

    /**
     * Returns the name of this SettingDefinition, or the name of the previous version of this SettingDefinition,
     * if {@code versionID} is old enough.<br>
     * This is not recursive.
     */
    public Settings.Name getNameForVersion(Version version) {
        if (previousVersionName == null || previousVersionName.lastVersionUsedIn().compareTo(version) <= 0) {
            return name;
        } else {
            return previousVersionName.name();
        }
    }
}
