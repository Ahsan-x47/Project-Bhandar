package com.bhandar.user;

public final class AdministratorAccess extends UserAccess {
    public AdministratorAccess() {
        super(Role.ADMIN);
    }

    @Override
    public boolean canManageUsers() {
        return true;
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