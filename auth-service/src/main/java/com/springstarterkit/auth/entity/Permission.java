package com.springstarterkit.auth.entity;

import com.springstarterkit.auth.enums.PermissionName;
import com.springstarterkit.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "permissions")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Permission extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "name", nullable = false, unique = true, length = 50)
    private PermissionName name;

    @Column(name = "description")
    private String description;
}
