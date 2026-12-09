package com.bhandar.user;

public abstract class UserAccess {
    private final Role role;

    protected UserAccess(Role role) {
        this.role = role;
    }

    public final Role role() {
        return role;
    }

    public abstract boolean canManageUsers();

    public abstract boolean canManageInventory();

    public abstract boolean canViewReports();
}