package com.bhandar.user;

public final class ManagerAccess extends UserAccess {
    public ManagerAccess() {
        super(Role.MANAGER);
    }

    @Override
    public boolean canManageUsers() {
        return false;
    }

    @Override
    public boolean canManageInventory() {
        return true;
    }

    @Override
    public boolean canViewReports() {
        return true;
    }
}