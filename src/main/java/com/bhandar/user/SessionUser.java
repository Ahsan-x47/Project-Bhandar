package com.bhandar.user;

public record SessionUser(long id, String username, String displayName, Role role) {
    public boolean canManageInventory() {
        return UserAccessFactory.forRole(role).canManageInventory();
    }

    public boolean canManageUsers() {
        return UserAccessFactory.forRole(role).canManageUsers();
    }

    public boolean canViewReports() {
        return UserAccessFactory.forRole(role).canViewReports();
    }
}