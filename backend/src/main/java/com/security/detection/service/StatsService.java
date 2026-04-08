package com.security.detection.service;

import com.security.detection.repo.DetectionTaskRepository;
import org.springframework.stereotype.Service;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class StatsService {

    private final DetectionTaskRepository taskRepo;

    @PersistenceContext
    private EntityManager em;

    public StatsService(DetectionTaskRepository taskRepo) {
        this.taskRepo = taskRepo;
    }

    
    public Map<String, Object> prSummary() {
        // 基于人工复核结果的“简版 PR”：CONFIRMED=TP, FALSE_POSITIVE=FP, MISSED=FN
        Map<String, Object> m = new HashMap<>();
        List<Map<String, Object>> rows = em.createNativeQuery(
                "SELECT review_result AS k, COUNT(id) AS cnt FROM review_record GROUP BY review_result")
                .unwrap(org.hibernate.query.NativeQuery.class)
                .setResultTransformer(org.hibernate.transform.AliasToEntityMapResultTransformer.INSTANCE)
                .getResultList();

        long tp = 0, fp = 0, fn = 0;
        for (Map<String, Object> r : rows) {
            String k = String.valueOf(r.get("k"));
            long cnt = Long.parseLong(String.valueOf(r.get("cnt")));
            if ("CONFIRMED".equalsIgnoreCase(k)) tp += cnt;
            if ("FALSE_POSITIVE".equalsIgnoreCase(k)) fp += cnt;
            if ("MISSED".equalsIgnoreCase(k)) fn += cnt;
        }

        double precision = (tp + fp) == 0 ? 0.0 : (double) tp / (double) (tp + fp);
        double recall = (tp + fn) == 0 ? 0.0 : (double) tp / (double) (tp + fn);

        m.put("tp", tp);
        m.put("fp", fp);
        m.put("fn", fn);
        m.put("precision", precision);
        m.put("recall", recall);
        return m;
    }

    public List<Map<String, Object>> confusionPairs(int limit) {
        // 基于复核修正类别构建简版“混淆矩阵”：pred=检测结果类别, actual=corrected_category
        // 只统计 corrected_category_id 不为空的记录
        return em.createNativeQuery(
                        "SELECT pred.category_name AS pred, act.category_name AS actual, COUNT(rr.id) AS cnt " +
                        "FROM review_record rr " +
                        "JOIN detection_result dr ON rr.task_id = dr.task_id " +
                        "JOIN dangerous_item_category pred ON dr.category_id = pred.id " +
                        "JOIN dangerous_item_category act ON rr.corrected_category_id = act.id " +
                        "WHERE rr.corrected_category_id IS NOT NULL " +
                        "GROUP BY pred.category_name, act.category_name " +
                        "ORDER BY cnt DESC " +
                        "LIMIT :lim")
                .setParameter("lim", limit)
                .unwrap(org.hibernate.query.NativeQuery.class)
                .setResultTransformer(org.hibernate.transform.AliasToEntityMapResultTransformer.INSTANCE)
                .getResultList();
    }


    public Map<String, Object> dashboard() {
        Map<String, Object> m = new HashMap<>();
        m.put("task_total", taskRepo.count());
        m.put("task_success", countByStatuses("SUCCESS", "PARTIAL_SUCCESS"));
        m.put("task_failed", countByStatuses("FAILED"));
        m.put("task_video", countByTaskType("VIDEO"));
        m.put("task_frame", countByTaskType("FRAME"));
        m.put("hit_total", countHit());

        m.put("by_category", byCategory());
        m.put("by_model", byModel());
        m.put("last_7_days", lastNDays(7));
        return m;
    }

    private long countByStatuses(String... statuses) {
        Long v = (Long) em.createQuery("select count(t) from DetectionTask t where t.status in :statuses")
                .setParameter("statuses", java.util.Arrays.asList(statuses))
                .getSingleResult();
        return v == null ? 0 : v;
    }

    private long countByTaskType(String taskType) {
        Long v = (Long) em.createQuery("select count(t) from DetectionTask t where t.taskType=:tt")
                .setParameter("tt", taskType)
                .getSingleResult();
        return v == null ? 0 : v;
    }

    private long countHit() {
        Long v = (Long) em.createQuery("select count(t) from DetectionTask t where t.hitFlag=1")
                .getSingleResult();
        return v == null ? 0 : v;
    }

    private List<Map<String, Object>> byCategory() {
        // 统计每个类别命中次数（按 detection_result）
        return em.createNativeQuery(
                        "SELECT c.category_name AS name, COUNT(r.id) AS cnt " +
                        "FROM detection_result r " +
                        "JOIN dangerous_item_category c ON r.category_id=c.id " +
                        "GROUP BY c.category_name ORDER BY cnt DESC")
                .unwrap(org.hibernate.query.NativeQuery.class)
                .setResultTransformer(org.hibernate.transform.AliasToEntityMapResultTransformer.INSTANCE)
                .getResultList();
    }

    private List<Map<String, Object>> byModel() {
        return em.createNativeQuery(
                        "SELECT m.model_name AS name, COUNT(t.id) AS cnt " +
                        "FROM detection_task t " +
                        "JOIN model_version m ON t.model_version_id=m.id " +
                        "GROUP BY m.model_name ORDER BY cnt DESC")
                .unwrap(org.hibernate.query.NativeQuery.class)
                .setResultTransformer(org.hibernate.transform.AliasToEntityMapResultTransformer.INSTANCE)
                .getResultList();
    }

    private List<Map<String, Object>> lastNDays(int days) {
        // 按日期统计任务量
        return em.createNativeQuery(
                        "SELECT DATE(t.created_at) AS day, COUNT(t.id) AS cnt " +
                        "FROM detection_task t " +
                        "WHERE t.created_at >= DATE_SUB(CURDATE(), INTERVAL :n DAY) " +
                        "GROUP BY DATE(t.created_at) ORDER BY day ASC")
                .setParameter("n", days)
                .unwrap(org.hibernate.query.NativeQuery.class)
                .setResultTransformer(org.hibernate.transform.AliasToEntityMapResultTransformer.INSTANCE)
                .getResultList();
    }
}
