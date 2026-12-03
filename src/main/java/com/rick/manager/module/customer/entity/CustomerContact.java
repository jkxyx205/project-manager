package com.rick.manager.module.customer.entity;

import com.rick.db.dto.BaseEntity;
import com.rick.db.plugin.dao.annotation.Column;
import com.rick.db.plugin.dao.annotation.Table;
import lombok.*;
import lombok.experimental.FieldDefaults;
import lombok.experimental.SuperBuilder;

/**
 * 客户联系人
 *
 * @author Rick.Xu
 * @date 2026/12/2
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@SuperBuilder
@Table(value = "t_customer_contact", comment = "客户联系人")
public class CustomerContact extends BaseEntity<Long> {

    /**
     * 关联 t_customer.id
     */
    Long instanceId;

    /**
     * 联系人
     */
    String name;

    /**
     * 电话/WhatsApp
     */
    String phone;

    /**
     * 邮箱
     */
    String mail;

    /**
     * 职位
     */
    String title;

    /**
     * 首选项联系人
     * <p>primary 是 MySQL 保留字，框架生成 SQL 不加反引号，物理列名用 is_primary</p>
     */
    @Column("is_primary")
    Boolean primary;
}
