package com.rick.manager.module;

import com.google.common.collect.Lists;
import com.rick.db.service.support.Params;
import com.rick.formflow.form.cpn.core.CpnConfigurer;
import com.rick.formflow.form.cpn.core.CpnTypeEnum;
import com.rick.formflow.form.cpn.core.Form;
import com.rick.formflow.form.service.CpnConfigurerService;
import com.rick.formflow.form.service.FormCpnService;
import com.rick.formflow.form.service.FormService;
import com.rick.formflow.form.valid.CustomizeRegex;
import com.rick.formflow.form.valid.Length;
import com.rick.formflow.form.valid.Required;
import com.rick.formflow.form.valid.core.Validator;
import com.rick.manager.module.customer.dao.CustomerDAO;
import com.rick.manager.module.customer.entity.Customer;
import com.rick.manager.module.customer.entity.Record;
import com.rick.meta.dict.model.DictValue;
import com.rick.report.core.entity.Report;
import com.rick.report.core.model.*;
import com.rick.report.core.service.ReportService;
import com.rick.report.core.support.ReportConstants;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author Rick.Xu
 * @date 2024-09-14 14:27:32
 */
@SpringBootTest
public class CustomerTest {

    @Autowired
    private FormCpnService formCpnService;

    @Autowired
    private CpnConfigurerService cpnConfigurerService;

    @Autowired
    private FormService formService;

    @Autowired
    private ReportService reportService;

    @Autowired
    private CustomerDAO customerDAO;

    @Test
    public void testForm() {
        // 设计控件
        List<CpnConfigurer> cpnConfigurerList = createCpnConfigurerList();
        cpnConfigurerService.saveOrUpdate(cpnConfigurerList);
        // 创建表
        Form form = formService.saveOrUpdate(Form.builder()
                .id(866354416721108992L)
                .code("t_customer")
                .tableName("t_customer")
//                // 1. 弹出框
//                .tplName("tpl/form/form-full") // 弹出框显示需要使用 tpl/form/form-full
                .tplName("modules/customer") // 自定义
                .additionalInfo(Params.builder(1).pv("showSaveFormBtn", false).build())
                .name("客户信息")
                .formAdviceName("customerFormAdvice")
                .repositoryName("customerDAO")
                .storageStrategy(Form.StorageStrategyEnum.CREATE_TABLE)
                .build());
        // 关联关系
        formCpnService.saveOrUpdateByConfigIds(form.getId(), cpnConfigurerList.stream().map(CpnConfigurer::getId).collect(Collectors.toList()));
        System.out.println("form id = " + form.getId());
    }

    private List<CpnConfigurer> createCpnConfigurerList() {
        // 文本校验器
        List<Validator> textValidatorList = Lists.newArrayListWithExpectedSize(2);
        textValidatorList.add(new Required(true));
        textValidatorList.add(new Length(32));

        CustomizeRegex codeRegex = new CustomizeRegex("^[0-9a-zA-Z_\\/%\\-]{1,}$", "CODE只能包含数字、字母、下划线、中划线");

        List<Validator> codeRegexValidatorList = Lists.newArrayList(textValidatorList);
        codeRegexValidatorList.add(codeRegex);

        CpnConfigurer codeCpn = CpnConfigurer.builder()
                .cpnType(CpnTypeEnum.TEXT)
                .name("code")
                .label("编号")
                .placeholder("请输入编号")
                .validatorList(codeRegexValidatorList)
                .build();

        CpnConfigurer nameCpn = CpnConfigurer.builder()
                .cpnType(CpnTypeEnum.TEXT)
                .name("name")
                .label("客户")
                .placeholder("请输入客户")
                .validatorList(textValidatorList)
                .build();

        CpnConfigurer nationalCpn = CpnConfigurer.builder()
                .cpnType(CpnTypeEnum.GROUP_SELECT)
                .name("national")
                .datasource("t_country")
                .label("国家")
                .build();

        CpnConfigurer addressCpn = CpnConfigurer.builder()
                .cpnType(CpnTypeEnum.TEXT)
                .name("address")
                .label("地址")
                .placeholder("请输入地址")
                .build();

        CpnConfigurer contactNameCpn = CpnConfigurer.builder()
                .cpnType(CpnTypeEnum.TEXT)
                .name("contactName")
                .label("联系人")
                .placeholder("请输入联系人")
                .validatorList(textValidatorList)
                .build();

        CpnConfigurer contactPhoneCpn = CpnConfigurer.builder()
                .cpnType(CpnTypeEnum.TEXT)
                .name("contactPhone")
                .label("电话")
                .placeholder("请输入电话")
                .build();

        CpnConfigurer contactMailCpn = CpnConfigurer.builder()
                .cpnType(CpnTypeEnum.TEXT)
                .name("contactMail")
                .label("邮箱")
                .placeholder("请输入邮箱")
                .build();

        CpnConfigurer whatsappCpn = CpnConfigurer.builder()
                .cpnType(CpnTypeEnum.TEXT)
                .name("whatsApp")
                .label("Whats App")
                .placeholder("请输入Whats App")
                .build();

        CpnConfigurer positionCpn = CpnConfigurer.builder()
                .cpnType(CpnTypeEnum.TEXT)
                .name("position")
                .label("职位")
                .placeholder("请输入职位")
                .build();

        CpnConfigurer websiteCpn = CpnConfigurer.builder()
                .cpnType(CpnTypeEnum.TEXT)
                .name("website")
                .label("公司网站")
                .placeholder("请输入公司网站")
                .build();

        CpnConfigurer remarkCpn = CpnConfigurer.builder()
                .cpnType(CpnTypeEnum.TEXTAREA)
                .name("remark")
                .label("备注")
                .placeholder("请输入备注")
                .build();

        List<CpnConfigurer> cpnConfigurerList = Lists.newArrayList(codeCpn, nameCpn, nationalCpn, addressCpn, contactNameCpn, contactPhoneCpn, contactMailCpn, whatsappCpn, positionCpn, websiteCpn, remarkCpn);
        return cpnConfigurerList;
    }
    @Test
    public void testReport() {
        Report report = Report.builder()
                .code("t_customer")// 　建议和数据库表名保持一致
//                .tplName("tpl/list/ajax_list") // 拷贝模版页面到指定目录
                .tplName("tpl/list/list") // 没有特殊要求使用模版页面
//                .tplName("tpl/list/ajax_list") // 没有特殊要求使用模版页面
                .name("客户")
                .reportAdviceName("customerReportAdvice")
                .additionalInfo(Params.builder(1).pv("operator-bar", true) // 显示操作按钮
                        .pv(ReportConstants.ADDITIONAL_FORM_ACTION, ReportConstants.ADDITIONAL_LINK)
                        .pv(ReportConstants.ADDITIONAL_FORM_ID, "866354416721108992")
                        .build()) // 显示操作按钮
                .querySql("SELECT t_customer.name AS \"name\", t_customer.national_code AS \"national\", t_customer.contact_name AS \"contactName\",t_customer.status AS \"status\",t_customer.remark AS \"remark\",t_customer.code AS \"code\",t_customer.create_by AS \"createBy\",t_customer.create_time AS \"createTime\",t_customer.update_by AS \"updateBy\",t_customer.update_time AS \"updateTime\",t_customer.is_deleted AS \"deleted\",t_customer.id AS \"id\" FROM t_customer WHERE " +
                        "(name LIKE :keyword OR contact_name LIKE :keyword OR contact_phone LIKE :keyword OR contact_mail LIKE :keyword OR whats_app LIKE :keyword OR id = :id) AND is_deleted = 0")
                .queryFieldList(Arrays.asList(
//                        new QueryField("code", "编号"),
//                        new QueryField("id", "客户", QueryField.Type.SEARCH_SELECT, "sys_dict_customer"),
                        new QueryField("keyword", "关键字")
//                        new QueryField("whatsApp", "whatsApp"),
//                        new QueryField("remark", "备注"),
//                        new QueryField("create_by", "创建人"),
//                        new QueryField("create_time", "创建时间", QueryField.Type.DATE_RANGE),
//                        new QueryField("update_by", "更新人"),
//                        new QueryField("update_time", "更新时间", QueryField.Type.DATE_RANGE)
                ))
                .reportColumnList(Arrays.asList(
                        new HiddenReportColumn("id"),
//                        new ReportColumn("code", "编号"),
                        new ReportColumn("name", "客户"),
                        new ReportColumn("national", "国家", false, "t_country", Arrays.asList("dictConverter")),
                        new ReportColumn("contactName", "联系人"),
                        // 以下跟进摘要列由 CustomerReportAdvice.beforeSetRow 计算填充（算法与「跟进面板」一致）
                        new ReportColumn("status", "所属阶段", false),
                        new ReportColumn("latestCommunication", "最近一次跟进沟通方式", false),
                        new ReportColumn("latestFollowupTime", "最近一次跟进时间（中国时间）", false).setColumnWidth(130).setAlign(AlignEnum.CENTER),
                        new ReportColumn("latestFollowupRecord", "最近一次跟进记录", false).setTooltip(true),
                        new ReportColumn("intervalDays", "跟进间隔时间（天）", false).setColumnWidth(90).setAlign(AlignEnum.CENTER),
                        new ReportColumn("nextPlanDescription", "下一次跟进计划", false).setTooltip(true),
                        new ReportColumn("nextPlanTime", "下一次跟进时间（中国时间 + 客户国家时间）", false).setColumnWidth(240)
//                        new ReportColumn("whatsApp", "Whats App")
//                        new ReportColumn("remark", "备注"),
//                        new ReportColumn("createBy", "创建人"),
//                        new ReportColumn("createTime", "创建时间", false, null, Arrays.asList("localDateTimeConverter")).setColumnWidth(120).setAlign(AlignEnum.CENTER).setType(ReportColumn.TypeEnum.DATETIME),
//                        new ReportColumn("updateBy", "更新人"),
//                        new ReportColumn("updateTime", "更新时间", false, null, Arrays.asList("localDateTimeConverter")).setColumnWidth(120).setAlign(AlignEnum.CENTER).setType(ReportColumn.TypeEnum.DATETIME)
                ))
                .pageable(true)
                .sidx("createTime")
                .sord(SordEnum.DESC)
                .build();

        reportService.saveOrUpdate(report);
        System.out.println("=========reportId = " + report.getId());
    }

    @Test
    public void testInsert() {
        customerDAO.insertOrUpdate(
                Customer.builder()
                        .code("1123")
                        .name("Test")
                        .address("China")
                        .postcode("225433")
                        .national(new DictValue("57"))
//                        .contactName("联系人")
//                        .contactPhone("18878787762")
//                        .contactTitle("采购经理")
//                        .contactMail("2332@qq.com")
                        .website("https://www.baidu.com")
                        .facebook("fb")
                        .youTube("yt")
                        .instagram("ins")
                        .linkedin("lk")
                        .customerType("WHOLESALE")
                        .source("FRIEND")
                        .level("S")
                        .requirement("客户需求")
                        .purchasePlan(Record.builder()
                                .category(Record.CategoryEnum.PURCHASE_PLAN)
                                .content("采购计划4")
                                .build())
                        .backgroundInvestigation(Record.builder()
                                .category(Record.CategoryEnum.BACKGROUND_INVESTIGATION)
                                .content("背景记录4")
                                .build())
                        .status("1")
                        .remark("mk")
                        .build()
        );
    }

    @Test
    public void testSelectByCode() {
        Customer customer = customerDAO.selectByCode("1123").get();
    }
}
