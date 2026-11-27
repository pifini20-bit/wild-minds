/*
 * Copyright (c) Forge Development LLC and contributors
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.wildminds.port.neoforged.neoforge.server.permission.handler;

import java.util.Collection;
import com.wildminds.port.neoforged.neoforge.server.permission.nodes.PermissionNode;

@FunctionalInterface
public interface IPermissionHandlerFactory {
    IPermissionHandler create(Collection<PermissionNode<?>> permissions);
}
