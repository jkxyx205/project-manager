package com.rick.manager.module.customer.dao;

import com.rick.db.plugin.dao.core.EntityDAOImpl;
import com.rick.db.service.support.Params;
import com.rick.manager.module.customer.entity.CustomerContact;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * @author Rick.Xu
 * @date 2026/12/2
 */
@Repository
public class CustomerContactDAO extends EntityDAOImpl<CustomerContact, Long> {

    public List<CustomerContact> selectByInstanceId(Long instanceId) {
        return selectByParamsWithoutCascade(Params.builder(1).pv("instanceId", instanceId).build(),
                "instance_id = :instanceId and is_deleted = 0");
    }
}
