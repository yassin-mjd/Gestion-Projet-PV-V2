package org.yassine.usersservice.security;

import org.yassine.usersservice.enums.Role;

import java.util.EnumSet;
import java.util.List;

public final class RolePermissions {

    private RolePermissions() {
    }

    public static List<String> forRole(Role role) {
        EnumSet<Permission> permissions = switch (role) {
            case ADMIN -> EnumSet.allOf(Permission.class);
            case PROJECT_MANAGER -> EnumSet.of(
                    Permission.USER_DIRECTORY_READ,
                    Permission.REQUEST_READ_ASSIGNED,
                    Permission.REQUEST_ASSIGN_SELF,
                    Permission.REQUEST_STUDY,
                    Permission.REQUEST_STATUS_MANAGE,
                    Permission.REQUEST_DOCUMENTS,
                    Permission.QUOTE_CREATE,
                    Permission.QUOTE_READ_ALL,
                    Permission.QUOTE_MANAGE,
                    Permission.PAYMENT_CREATE,
                    Permission.PAYMENT_READ_ALL,
                    Permission.PAYMENT_CONFIRM,
                    Permission.INVOICE_READ_ALL,
                    Permission.PROJECT_CREATE,
                    Permission.PROJECT_READ_ASSIGNED,
                    Permission.PROJECT_PLAN,
                    Permission.PROJECT_TASK_UPDATE,
                    Permission.PROJECT_ASSIGN_TECHNICIAN,
                    Permission.PROJECT_CLOSE,
                    Permission.INTERVENTION_CREATE,
                    Permission.INTERVENTION_READ_ALL,
                    Permission.INTERVENTION_UPDATE,
                    Permission.INTERVENTION_STATUS_UPDATE,
                    Permission.INTERVENTION_VALIDATE,
                    Permission.INTERVENTION_PHOTO_UPLOAD,
                    Permission.INVENTORY_READ,
                    Permission.INVENTORY_MANAGE,
                    Permission.MATERIAL_REQUEST_REVIEW,
                    Permission.RESERVATION_CONSUME
            );
            case TECHNICIAN -> EnumSet.of(
                    Permission.PROJECT_READ_ASSIGNED,
                    Permission.PROJECT_TASK_UPDATE,
                    Permission.INTERVENTION_READ_ASSIGNED,
                    Permission.INTERVENTION_STATUS_UPDATE,
                    Permission.INTERVENTION_COMPLETE,
                    Permission.INTERVENTION_PHOTO_UPLOAD,
                    Permission.INVENTORY_READ,
                    Permission.MATERIAL_REQUEST_CREATE,
                    Permission.RESERVATION_CONSUME
            );
            case CLIENT -> EnumSet.of(
                    Permission.REQUEST_CREATE,
                    Permission.REQUEST_READ_OWN,
                    Permission.REQUEST_CANCEL_OWN,
                    Permission.REQUEST_DOCUMENTS,
                    Permission.QUOTE_READ_OWN,
                    Permission.QUOTE_RESPOND,
                    Permission.PAYMENT_CREATE,
                    Permission.PAYMENT_READ_OWN,
                    Permission.INVOICE_READ_OWN,
                    Permission.PROJECT_READ_OWN
            );
        };
        return permissions.stream().map(Enum::name).toList();
    }
}
