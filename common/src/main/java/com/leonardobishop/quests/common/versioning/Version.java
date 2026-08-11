package com.leonardobishop.quests.common.versioning;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

@SuppressWarnings("ClassCanBeRecord")
@NullMarked
public final class Version implements Comparable<Version> {

    private static final int MIN_INT_PART_VALUE = 0;

    private enum CustomPart {
        BUILD("build");

        private final String name;
        private final int value;

        CustomPart(final String name) {
            this.name = name;
            this.value = Integer.MIN_VALUE + this.ordinal(); // only unsigned ints are used in numeric version parts

            //noinspection ConstantValue
            if (this.value >= MIN_INT_PART_VALUE) {
                throw new IllegalStateException("custom part value must be negative");
            }
        }

        public String getName() {
            return this.name;
        }

        public int getValue() {
            return this.value;
        }

        private static final Map<String, CustomPart> byNameMap;
        private static final Map<Integer, CustomPart> byValueMap;

        static {
            final Map<String, CustomPart> mutByNameMap = new HashMap<>();
            final Map<Integer, CustomPart> mutByValueMap = new HashMap<>();

            for (final CustomPart part : values()) {
                mutByNameMap.put(part.name, part);
                mutByValueMap.put(part.value, part);
            }

            byNameMap = Collections.unmodifiableMap(mutByNameMap);
            byValueMap = Collections.unmodifiableMap(mutByValueMap);
        }

        public static @Nullable CustomPart getByName(final String name) {
            return byNameMap.get(name);
        }

        public static @Nullable CustomPart getByValue(final int value) {
            return byValueMap.get(value);
        }
    }

    public static final Version V1_8 = new Version(1, 8);
    public static final Version V1_9 = new Version(1, 9);
    public static final Version V1_11 = new Version(1, 11);
    public static final Version V1_11_2 = new Version(1, 11, 2);
    public static final Version V1_14 = new Version(1, 14);
    public static final Version V1_15_2 = new Version(1, 15, 2);
    public static final Version V1_16 = new Version(1, 16);
    public static final Version V1_17 = new Version(1, 17);
    public static final Version V1_19_2 = new Version(1, 19, 2);
    public static final Version V1_20 = new Version(1, 20);
    public static final Version V1_20_4 = new Version(1, 20, 4);
    public static final Version V1_21_2 = new Version(1, 21, 2);
    public static final Version V1_21_6 = new Version(1, 21, 6);
    public static final Version V1_21_11 = new Version(1, 21, 11);
    public static final Version UNKNOWN = new Version(Integer.MAX_VALUE);

    private final @Nullable String preRelease;
    private final @Nullable String buildMetaData;
    private final int[] versionParts;

    private Version(final @Nullable String preRelease, final @Nullable String buildMetaData, final int... versionParts) {
        this.preRelease = preRelease;
        this.buildMetaData = buildMetaData;
        this.versionParts = versionParts;
    }

    private Version(final int... versionParts) {
        this(null, null, versionParts);
    }

    public boolean isHigherThan(final Version other) {
        return this.compareTo(other) > 0;
    }

    public boolean isHigherOrEqualTo(final Version other) {
        return this.compareTo(other) >= 0;
    }

    public boolean isEqualTo(final Version other) {
        return this.compareTo(other) == 0;
    }

    public boolean isLowerOrEqualTo(final Version other) {
        return this.compareTo(other) <= 0;
    }

    public boolean isLowerThan(final Version other) {
        return this.compareTo(other) < 0;
    }

    /**
     * Compares two versions part by part.
     *
     * <p>
     * Parts which are not present in one of the versions are treated as zeros, so {@code 26.2}
     * and {@code 26.2.0} are equal. Custom parts (such as the {@code build} one used by Paper
     * in {@code 26.2.build.111-stable}) carry no precedence on their own - a version which only
     * continues with a custom part is equal to the one which ends earlier, so {@code 26.2.build.111}
     * and {@code 26.2} are equal as well. Two versions sharing the same custom part are still
     * compared by the parts following it, so {@code 26.2.build.111} is higher than {@code 26.2.build.92}.
     * </p>
     */
    @Override
    public int compareTo(final Version other) {
        final int thisCoreLength = coreLength(this.versionParts);
        final int otherCoreLength = coreLength(other.versionParts);

        final int coreDiff = compareParts(this.versionParts, 0, thisCoreLength, other.versionParts, 0, otherCoreLength);

        if (coreDiff != 0) {
            return coreDiff;
        }

        // both versions describe the same release, so only the custom parts are left to compare
        final boolean thisHasCustomPart = thisCoreLength != this.versionParts.length;
        final boolean otherHasCustomPart = otherCoreLength != other.versionParts.length;

        // a custom part on its own carries no precedence, e.g. 26.2.build.111 is a build of 26.2
        if (!thisHasCustomPart || !otherHasCustomPart) {
            return 0;
        }

        final int customPartDiff = this.versionParts[thisCoreLength] - other.versionParts[otherCoreLength];

        if (customPartDiff != 0) {
            return customPartDiff;
        }

        return compareParts(
                this.versionParts, thisCoreLength + 1, this.versionParts.length,
                other.versionParts, otherCoreLength + 1, other.versionParts.length
        );
    }

    /**
     * Gets the amount of the leading numeric parts of the given version parts, which is the index
     * of the first custom part or the total amount of the parts if there is no custom part at all.
     */
    private static int coreLength(final int[] versionParts) {
        for (int i = 0; i < versionParts.length; i++) {
            if (versionParts[i] < MIN_INT_PART_VALUE) {
                return i;
            }
        }

        return versionParts.length;
    }

    private static int compareParts(final int[] parts, final int fromIndex, final int toIndex,
                                    final int[] otherParts, final int otherFromIndex, final int otherToIndex) {
        final int length = toIndex - fromIndex;
        final int otherLength = otherToIndex - otherFromIndex;
        final int commonLength = Math.min(length, otherLength);

        for (int i = 0; i < commonLength; i++) {
            final int versionPart = parts[fromIndex + i];
            final int otherVersionPart = otherParts[otherFromIndex + i];

            // custom part values are close to Integer.MIN_VALUE, so subtracting them could overflow
            if (versionPart < MIN_INT_PART_VALUE || otherVersionPart < MIN_INT_PART_VALUE) {
                final int comparison = Integer.compare(versionPart, otherVersionPart);

                if (comparison != 0) {
                    return comparison;
                }

                continue;
            }

            final int diff = versionPart - otherVersionPart;

            if (diff != 0) {
                return diff;
            }
        }

        for (int i = commonLength; i < length; i++) {
            final int versionPart = parts[fromIndex + i];

            if (versionPart != 0) {
                return versionPart;
            }
        }

        for (int i = commonLength; i < otherLength; i++) {
            final int otherVersionPart = otherParts[otherFromIndex + i];

            if (otherVersionPart != 0) {
                return -otherVersionPart;
            }
        }

        return 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.preRelease, this.buildMetaData, Arrays.hashCode(this.versionParts));
    }

    @Override
    public boolean equals(final Object other) {
        if (other == null || this.getClass() != other.getClass()) {
            return false;
        }

        final Version otherVersion = (Version) other;

        return Objects.equals(this.preRelease, otherVersion.preRelease)
                && Objects.equals(this.buildMetaData, otherVersion.buildMetaData)
                && Objects.deepEquals(this.versionParts, otherVersion.versionParts);
    }

    public String toClassNameString() {
        final StringBuilder builder = new StringBuilder();

        builder.append('V');

        for (int i = 0; i < this.versionParts.length; i++) {
            builder.append(this.versionParts[i]);

            if (i != this.versionParts.length - 1) {
                builder.append('_');
            }
        }

        return builder.toString();
    }

    @Override
    public String toString() {
        final StringBuilder builder = new StringBuilder();

        for (int i = 0; i < this.versionParts.length; i++) {
            final int versionPart = this.versionParts[i];

            if (versionPart >= MIN_INT_PART_VALUE) {
                builder.append(versionPart);
            } else {
                final CustomPart customPart = CustomPart.getByValue(versionPart);

                if (customPart != null) {
                    builder.append(customPart.getName());
                } else {
                    throw new IllegalStateException("Failed to serialize (" + versionPart + ") version part");
                }
            }

            if (i != this.versionParts.length - 1) {
                builder.append('.');
            }
        }

        if (this.preRelease != null) {
            builder.append('-');
            builder.append(this.preRelease);
        }

        if (this.buildMetaData != null) {
            builder.append('+');
            builder.append(this.buildMetaData);
        }

        return builder.toString();
    }

    public static Version fromString(final String str) throws IllegalArgumentException {
        final int minusIndex = str.indexOf('-');
        final int plusIndex = str.indexOf('+', minusIndex + 1);

        final String preRelease = minusIndex != -1
                ? str.substring(minusIndex + 1, plusIndex != -1 ? plusIndex : str.length())
                : null;

        final String buildMetaData = plusIndex != -1
                ? str.substring(plusIndex + 1)
                : null;

        final int optionalIndex = minusIndex != -1 ? minusIndex : plusIndex;
        final String versionCore = optionalIndex != -1 ? str.substring(0, optionalIndex) : str;
        final String[] stringVersionParts = versionCore.split("\\.");
        final int[] versionParts = new int[stringVersionParts.length];

        for (int i = 0; i < stringVersionParts.length; i++) {
            final String stringVersionPart = stringVersionParts[i];
            final CustomPart customPart = CustomPart.getByName(stringVersionPart);
            final int versionPart;

            if (customPart != null) {
                versionPart = customPart.getValue();
            } else {
                try {
                    versionPart = Integer.parseUnsignedInt(stringVersionPart);
                } catch (final NumberFormatException e) {
                    throw new IllegalArgumentException("Unparsable version part: '" + stringVersionPart + "'");
                }
            }

            versionParts[i] = versionPart;
        }

        return new Version(preRelease, buildMetaData, versionParts);
    }
}
