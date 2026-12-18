/*
 * This file is licensed under the MIT license.
 * Origin : Leaves (https://github.com/LeavesMC/Leaves)
 */

package org.leavesmc.leaves.plugin;

import java.util.Set;
import org.jspecify.annotations.NullMarked;

@NullMarked
public interface FeatureManager {
    Set<String> getAvailableFeatures();

    boolean isFeatureAvailable(String feature);
}
