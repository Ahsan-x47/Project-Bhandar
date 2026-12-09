package com.bhandar.user;

public final class CashierAccess extends UserAccess {
    public CashierAccess() {
        super(Role.CASHIER);
    }

    @Override
    public boolean canManageUsers() {
        return false;
    }

    @Override
    public boolean canManageInventory() {
        return false;
    }

    @Override
    public boolean canViewReports() {
        return false;
    }
}