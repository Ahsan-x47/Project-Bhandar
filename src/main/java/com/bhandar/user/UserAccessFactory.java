package com.bhandar.user;

public final class UserAccessFactory {
    private UserAccessFactory() {
    }

    public static UserAccess forRole(Role role) {
        return switch (role) {
            case ADMIN -> new AdministratorAccess();
            case MANAGER -> new ManagerAccess();
            case CASHIER -> new CashierAccess();
        };
    }
}