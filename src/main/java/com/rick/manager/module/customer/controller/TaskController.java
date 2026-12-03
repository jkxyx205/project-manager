package com.rick.manager.module.customer.controller;

import com.rick.db.service.SharpService;
import com.rick.db.service.support.Params;
import com.rick.manager.module.customer.dao.CustomerDAO;
import com.rick.manager.module.customer.dao.CustomerTaskDAO;
import com.rick.manager.module.customer.entity.Customer;
import com.rick.manager.module.customer.entity.CustomerTask;
import com.rick.meta.dict.entity.Dict;
import com.rick.meta.dict.service.DictService;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 跟进面板：以表格统一展示每个客户的跟进摘要（最近一次记录 + 下一次计划）。
 *
 * @author Rick.Xu
 * @date 2026/9/30
 */
@Slf4j
@Controller
@RequestMapping("tasks")
public class TaskController {

    private static final ZoneId BEIJING_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final SharpService sharpService;
    private final CustomerTaskDAO taskDAO;
    private final CustomerDAO customerDAO;
    private final DictService dictService;

    public TaskController(SharpService sharpService, CustomerTaskDAO taskDAO, CustomerDAO customerDAO, DictService dictService) {
        this.sharpService = sharpService;
        this.taskDAO = taskDAO;
        this.customerDAO = customerDAO;
        this.dictService = dictService;
    }

    /** 有跟进任务的客户（含国家、时区；联系人取首选联系人 is_primary = 1） */
    private static final String SQL_CUSTOMERS =
            "SELECT c.id, c.code, c.name, c.status, " +
            "co.cname AS country_name, co.timezone AS country_timezone, " +
            "(SELECT pc.name FROM t_customer_contact pc " +
            "WHERE pc.instance_id = c.id AND pc.is_primary = 1 AND pc.is_deleted = 0 LIMIT 1) AS contact_name " +
            "FROM t_customer c " +
            "LEFT JOIN t_country co ON co.id = c.national_code " +
            "WHERE c.is_deleted = 0 " +
            "AND EXISTS (SELECT 1 FROM t_customer_task t WHERE t.instance_id = c.id AND type = 'PLAN' AND t.is_deleted = 0)";

    /** 全部跟进详情（未删） */
    private static final String SQL_TASKS =
            "SELECT id, instance_id, type, beijing_time, communication, description, completed " +
            "FROM t_customer_task " +
            "WHERE is_deleted = 0 " +
            "ORDER BY instance_id, beijing_time";

    @GetMapping
    public String gotoTask(Model model) {
        List<CustomerWithCountry> customers = sharpService.query(SQL_CUSTOMERS, Collections.emptyMap(), CustomerWithCountry.class);
        List<TaskRaw> tasks = sharpService.query(SQL_TASKS, Collections.emptyMap(), TaskRaw.class);

        Map<String, String> statusLabels = toLabelMap("STATUS");
        Map<String, String> commLabels = toLabelMap("COMMUNICATION");

        Map<Long, List<TaskRaw>> tasksByCustomer = tasks.stream()
                .collect(Collectors.groupingBy(TaskRaw::getInstanceId, LinkedHashMap::new, Collectors.toList()));

        // 标色边界（北京时间）：下一次跟进时间 ≤ 今天 23:59:59 标红，≤ 明天 23:59:59 标橙
        LocalDate today = LocalDate.now(BEIJING_ZONE);
        LocalDateTime endOfToday = today.atTime(23, 59, 59);
        LocalDateTime endOfTomorrow = today.plusDays(1).atTime(23, 59, 59);

        List<FollowupPanelRow> rows = new ArrayList<>();
        for (CustomerWithCountry c : customers) {
            List<TaskRaw> cTasks = tasksByCustomer.getOrDefault(c.id, Collections.emptyList());

            // 全部跟进（含计划/记录）按北京时间升序，用于定位「最近一次记录」及其前一条
            List<TaskRaw> withTimeAsc = cTasks.stream()
                    .filter(t -> t.beijingTime != null)
                    .sorted(Comparator.comparing(a -> a.beijingTime))
                    .collect(Collectors.toList());

            // 最近一次记录 = 升序遍历中最后遇到的 RECORD；其前一条跟进（任意类型）用于算间隔
            TaskRaw latestRecord = null;
            TaskRaw prevBeforeLatest = null;
            for (int i = 0; i < withTimeAsc.size(); i++) {
                TaskRaw t = withTimeAsc.get(i);
                if ("RECORD".equals(t.type)) {
                    prevBeforeLatest = (i > 0) ? withTimeAsc.get(i - 1) : null;
                    latestRecord = t;
                }
            }

            // 下一次计划：未完成的 PLAN 中 beijing_time 最小
            TaskRaw nextPlan = cTasks.stream()
                    .filter(t -> "PLAN".equals(t.type) && !Boolean.TRUE.equals(t.completed) && t.beijingTime != null)
                    .min((a, b) -> a.beijingTime.compareTo(b.beijingTime))
                    .orElse(null);

            FollowupPanelRow row = new FollowupPanelRow();
            row.customerId = c.id;
            row.code = c.code;
            row.name = c.name;
            row.countryName = c.countryName;
            row.contactName = c.contactName;
            row.statusLabel = c.status == null ? "—" : statusLabels.getOrDefault(c.status, c.status);

            if (latestRecord != null) {
                row.latestCommunication = csvToLabels(latestRecord.communication, commLabels);
                row.latestTimeStr = latestRecord.beijingTime.format(FMT);
                row.latestRecordDescription = latestRecord.description == null || latestRecord.description.trim().isEmpty() ? "—" : latestRecord.description.trim();
            }
            // 跟进间隔时间 = 最近一次记录 − 其前一条跟进（天数，向上取整），与详情页算法一致
            if (latestRecord != null && prevBeforeLatest != null) {
                long ms = Duration.between(prevBeforeLatest.beijingTime, latestRecord.beijingTime).toMillis();
                row.intervalDays = String.valueOf((long) Math.ceil(ms / 86400000.0));
            }

            if (nextPlan != null) {
                String desc = nextPlan.description == null || nextPlan.description.trim().isEmpty() ? "无" : nextPlan.description.trim();
                row.nextPlanDescription = desc;
                row.nextPlanTaskId = nextPlan.id;
                row.nextTime = nextPlan.beijingTime;
                row.nextTimeChinaStr = nextPlan.beijingTime.format(FMT);
                row.nextTimeCountryStr = formatCountryTime(nextPlan.beijingTime, c.countryTimezone);
                if (!row.nextTime.isAfter(endOfToday)) {
                    row.urgencyClass = "row-overdue";
                } else if (!row.nextTime.isAfter(endOfTomorrow)) {
                    row.urgencyClass = "row-due-soon";
                }
            } else {
                row.nextPlanDescription = "无";
            }

            rows.add(row);
        }

        // 按「下一次跟进时间」倒序，无计划的排最后
        rows.sort(Comparator.comparing((FollowupPanelRow r) -> r.nextTime,
                Comparator.nullsLast(Comparator.naturalOrder())));

        Long customerFormId = sharpService.queryForObject(
                "select id from sys_form where code = :code",
                Params.builder(1).pv("code", "t_customer").build(), Long.class).orElse(null);

        model.addAttribute("rows", rows);
        model.addAttribute("customerFormId", customerFormId);
        return "task";
    }

    /** 标记某条「计划」类跟进完成。 */
    @PostMapping("{taskId}/complete")
    @ResponseBody
    public Map<String, Object> complete(@PathVariable Long taskId) {
        Optional<CustomerTask> opt = taskDAO.selectById(taskId);
        if (!opt.isPresent()) {
            return Collections.singletonMap("success", false);
        }
        CustomerTask task = opt.get();
        task.setType("RECORD");
//        task.setCompleted(true);
        taskDAO.update(task);
        return Collections.singletonMap("success", true);
    }

    /**
     * 保存（新增/更新）单条跟进详情：客户详情页「跟进记录」Tab 逐条独立保存用。
     * 保存后用该客户全部跟进重新同步客户的现阶段状态与标签，并随响应回传供前端回填。
     */
    @PostMapping("save")
    @ResponseBody
    public Map<String, Object> save(@RequestBody CustomerTask task) {
        Map<String, Object> res = new HashMap<>();
        if (task.getInstanceId() == null) {
            res.put("success", false);
            res.put("message", "缺少客户ID");
            return res;
        }
        if (task.getDescription() == null || task.getDescription().trim().isEmpty()) {
            res.put("success", false);
            res.put("message", "描述不能为空");
            return res;
        }
        if (task.getId() == null) {
            taskDAO.insert(task);
        } else {
            taskDAO.update(task);
        }
        Customer customer = customerDAO.resyncFromTasks(task.getInstanceId());
        res.put("success", true);
        // id 用字符串回传，避免 Long 超出 JS 安全整数范围丢精度
        res.put("id", String.valueOf(task.getId()));
        if (customer != null) {
            res.put("status", customer.getStatus());
            res.put("tags", customer.getTags());
        }
        return res;
    }

    /** 逻辑删除单条跟进详情，并重新同步客户的现阶段状态与标签。 */
    @PostMapping("{taskId}/delete")
    @ResponseBody
    public Map<String, Object> delete(@PathVariable Long taskId) {
        Optional<CustomerTask> opt = taskDAO.selectById(taskId);
        if (!opt.isPresent()) {
            return Collections.singletonMap("success", false);
        }
        taskDAO.deleteLogicallyById(taskId);
        Customer customer = customerDAO.resyncFromTasks(opt.get().getInstanceId());
        Map<String, Object> res = new HashMap<>();
        res.put("success", true);
        if (customer != null) {
            res.put("status", customer.getStatus());
            res.put("tags", customer.getTags());
        }
        return res;
    }

    private Map<String, String> toLabelMap(String type) {
        List<Dict> list = dictService.getDictByType(type);
        Map<String, String> map = new HashMap<>();
        if (list != null) {
            for (Dict d : list) {
                map.put(d.getName(), d.getLabel());
            }
        }
        return map;
    }

    private static String csvToLabels(String csv, Map<String, String> labelMap) {
        if (csv == null || csv.trim().isEmpty()) {
            return "—";
        }
        List<String> labels = new ArrayList<>();
        for (String s : csv.split(",")) {
            String v = s.trim();
            if (!v.isEmpty()) {
                labels.add(labelMap.getOrDefault(v, v));
            }
        }
        return labels.isEmpty() ? "—" : String.join("、", labels);
    }

    private static String formatCountryTime(LocalDateTime beijingTime, String timezone) {
        if (beijingTime == null || timezone == null || timezone.trim().isEmpty()) {
            return "—";
        }
        try {
            ZonedDateTime countryTime = beijingTime.atZone(BEIJING_ZONE).withZoneSameInstant(ZoneId.of(timezone));
            return countryTime.format(FMT);
        } catch (Exception e) {
            return "—";
        }
    }

    // ===== DTO =====

    @Getter
    @Setter
    public static class CustomerWithCountry {
        Long id;
        String code;
        String name;
        String contactName;
        String status;
        String countryName;
        String countryTimezone;
    }

    @Getter
    @Setter
    public static class TaskRaw {
        Long id;
        Long instanceId;
        String type;
        LocalDateTime beijingTime;
        String communication;
        String description;
        Boolean completed;
    }

    @Getter
    @Setter
    public static class FollowupPanelRow {
        Long customerId;
        String code;
        String name;
        String countryName;
        String contactName;
        String statusLabel;
        String latestCommunication = "—";
        String latestTimeStr = "—";
        String latestRecordDescription = "—";
        String intervalDays = "—";
        String nextPlanDescription = "无";
        /** 下一次跟进计划的 taskId，用于「操作完成」勾选 */
        Long nextPlanTaskId;
        String nextTimeChinaStr = "—";
        String nextTimeCountryStr = "—";
        /** 下一次跟进时间（北京），用于排序与标色 */
        LocalDateTime nextTime;
        /** 行标色 class：row-overdue=红（≤今天）/ row-due-soon=橙（≤明天）/ 空=正常 */
        String urgencyClass = "";
    }
}
