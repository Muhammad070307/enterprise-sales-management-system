
package com.esms.roles;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class RoleService {

    private final RoleRepository roleRepository;

    public RoleService(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    public List<RoleResponse> getAllRoles() {

        return roleRepository.findAll()
                .stream()
                .map(role -> new RoleResponse(
                        role.getId(),
                        role.getCode(),
                        role.getName(),
                        role.getPermissions()
                                .stream()
                                .sorted((a, b) ->
                                        a.getCode().compareToIgnoreCase(b.getCode()))
                                .map(permission ->
                                        new RoleResponse.PermissionResponse(
                                                permission.getId(),
                                                permission.getCode(),
                                                permission.getDescription()
                                        ))
                                .toList()
                ))
                .toList();
    }
}