package com.esms.config;

import com.esms.roles.Permission;
import com.esms.roles.PermissionRepository;
import com.esms.roles.Role;
import com.esms.roles.RoleRepository;
import com.esms.users.AppUser;
import com.esms.users.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@Order(1)
public class RolePermissionSeeder implements CommandLineRunner {

    private static final Logger logger =
            LoggerFactory.getLogger(RolePermissionSeeder.class);

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public RolePermissionSeeder(
            RoleRepository roleRepository,
            PermissionRepository permissionRepository,
            AppUserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    private Map<String, List<String>> rolePermissions() {
        Map<String, List<String>> roles = new LinkedHashMap<>();

        roles.put("SUPER_ADMIN", List.of(
                "dashboard.view",
                "users.view", "users.create", "users.update", "users.delete",
                "roles.view", "roles.manage",
                "products.view", "products.create", "products.update", "products.delete",
                "categories.view", "categories.manage",
                "customers.view", "customers.create", "customers.update", "customers.delete",
                "sales.view", "sales.create", "sales.update", "sales.cancel",
                "invoices.view", "invoices.create",
                "payments.view", "payments.record", "payments.refund",
                "inventory.view", "inventory.adjust",
                "reports.view", "reports.export",

                "suppliers.view",
                "suppliers.create",
                "suppliers.update",
                "suppliers.delete",

                "purchases.view",
                "purchases.create",
                "purchases.submit",
                "purchases.approve",
                "purchases.receive",
                "purchases.cancel"
        ));

        roles.put("SALES_MANAGER", List.of(
                "dashboard.view",
                "users.view",
                "products.view", "products.create", "products.update",
                "categories.view",
                "customers.view", "customers.create", "customers.update",
                "sales.view", "sales.create", "sales.update", "sales.cancel",
                "invoices.view", "invoices.create",
                "payments.view",
                "inventory.view",
                "reports.view", "reports.export",
                "suppliers.view",
                "purchases.view"
        ));

        roles.put("SALES_REPRESENTATIVE", List.of(
                "dashboard.view",
                "products.view",
                "categories.view",
                "customers.view", "customers.create", "customers.update",
                "sales.view", "sales.create",
                "invoices.view",
                "inventory.view"
        ));

      roles.put("CASHIER", List.of(
        "dashboard.view",
        "products.view",
        "customers.view",
        "sales.view",
        "sales.create",
        "invoices.view",
        "payments.view", "payments.record"
));

        return roles;
    }

    private Map<String, String> permissionDescriptions() {
        Map<String, String> descriptions = new LinkedHashMap<>();

        descriptions.put("dashboard.view", "View the application dashboard");

        descriptions.put("users.view", "View system users");
        descriptions.put("users.create", "Create system users");
        descriptions.put("users.update", "Update system users");
        descriptions.put("users.delete", "Deactivate or remove system users");

        descriptions.put("roles.view", "View system roles");
        descriptions.put("roles.manage", "Manage roles and permissions");

        descriptions.put("products.view", "View products");
        descriptions.put("products.create", "Create products");
        descriptions.put("products.update", "Update products");
        descriptions.put("products.delete", "Remove products");

        descriptions.put("categories.view", "View product categories");
        descriptions.put("categories.manage", "Manage product categories");

        descriptions.put("customers.view", "View customers");
        descriptions.put("customers.create", "Create customers");
        descriptions.put("customers.update", "Update customers");
        descriptions.put("customers.delete", "Remove customers");

        descriptions.put("sales.view", "View sales");
        descriptions.put("sales.create", "Create sales orders");
        descriptions.put("sales.update", "Update sales orders");
        descriptions.put("sales.cancel", "Cancel sales orders");

        descriptions.put("invoices.view", "View invoices");
        descriptions.put("invoices.create", "Create invoices");

        descriptions.put("payments.view", "View payments");
        descriptions.put("payments.record", "Record customer payments");
        descriptions.put("payments.refund", "Process payment refunds");

        descriptions.put("inventory.view", "View stock and inventory");
        descriptions.put("inventory.adjust", "Adjust inventory quantities");

        descriptions.put("reports.view", "View business reports");
        descriptions.put("reports.export", "Export business reports");

        descriptions.put("suppliers.view", "View suppliers");
        descriptions.put("suppliers.create", "Register new suppliers");
        descriptions.put("suppliers.update", "Update and activate or deactivate suppliers");
        descriptions.put("suppliers.delete", "Delete suppliers when no business records depend on them");

        descriptions.put("purchases.view", "View purchase orders");
        descriptions.put("purchases.create", "Create purchase orders");
        descriptions.put("purchases.submit", "Submit purchase orders for approval");
        descriptions.put("purchases.approve", "Approve or reject purchase orders");
        descriptions.put("purchases.receive", "Receive goods against approved purchase orders");
        descriptions.put("purchases.cancel", "Cancel eligible purchase orders");
         return descriptions;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Map<String, List<String>> assignments = rolePermissions();
        Map<String, String> descriptions = permissionDescriptions();

        Map<String, Permission> savedPermissions = new LinkedHashMap<>();

        descriptions.forEach((code, description) -> {
            Permission permission = permissionRepository
                    .findByCodeIgnoreCase(code)
                    .orElseGet(Permission::new);

            permission.setCode(code);
            permission.setDescription(description);

            savedPermissions.put(
                    code,
                    permissionRepository.save(permission)
            );
        });

        assignments.forEach((roleCode, permissionCodes) -> {
            Role role = roleRepository.findByCodeIgnoreCase(roleCode)
                    .orElseGet(Role::new);

            role.setCode(roleCode);
            role.setName(roleName(roleCode));

            Set<Permission> permissions = permissionCodes.stream()
                    .map(savedPermissions::get)
                    .collect(Collectors.toSet());

            role.setPermissions(permissions);
            roleRepository.save(role);
        });

        logger.info("ESMS roles and permissions have been initialized.");

        bootstrapSuperAdmin();
    }

    private String roleName(String code) {
        return switch (code) {
            case "SUPER_ADMIN" -> "Super Administrator";
            case "SALES_MANAGER" -> "Sales Manager";
            case "SALES_REPRESENTATIVE" -> "Sales Representative";
            case "CASHIER" -> "Cashier";
            default -> code;
        };
    }

    private void bootstrapSuperAdmin() {
        String email = System.getenv("ESMS_ADMIN_EMAIL");
        String fullName = System.getenv("ESMS_ADMIN_NAME");
        String password = System.getenv("ESMS_ADMIN_PASSWORD");

        boolean allMissing = email == null && fullName == null && password == null;

        if (allMissing) {
            logger.info("No Super Admin bootstrap credentials supplied. Skipping admin creation.");
            return;
        }

        if (email == null || fullName == null || password == null
                || email.isBlank() || fullName.isBlank() || password.isBlank()) {
            throw new IllegalStateException(
                    "To bootstrap the first Super Admin, provide ESMS_ADMIN_EMAIL, ESMS_ADMIN_NAME and ESMS_ADMIN_PASSWORD.");
        }

        if (password.length() < 12) {
            throw new IllegalStateException(
                    "The initial Super Admin password must contain at least 12 characters.");
        }

        if (userRepository.existsByEmailIgnoreCase(email.trim())) {
            logger.info("An account with the configured bootstrap email already exists. No account changes were made.");
            return;
        }

        Role superAdminRole = roleRepository.findByCodeIgnoreCase("SUPER_ADMIN")
                .orElseThrow(() -> new IllegalStateException(
                        "SUPER_ADMIN role was not initialized."));

        AppUser admin = new AppUser();
        admin.setFullName(fullName.trim());
        admin.setEmail(email.trim());
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setEnabled(true);
        admin.getRoles().add(superAdminRole);

        userRepository.save(admin);

        logger.info("Initial Super Admin account created successfully for the configured email.");
    }
}


