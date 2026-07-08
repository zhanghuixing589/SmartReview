package org.example.smartreview.module.search.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.example.smartreview.module.search.dto.SearchHistoryItem;
import org.example.smartreview.module.search.dto.SearchHistoryQuery;
import org.example.smartreview.module.search.entity.SearchHistory;
import org.example.smartreview.module.search.mapper.SearchHistoryMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 中文注释：SearchHistoryService 属于图纸智能快查与专业问答模块，承载业务流程，负责领域校验、数据组装以及跨 Mapper 或外部服务的编排。 该模块会衔接检索、问答和定位引用，需要明确前后端约定及 AI 结果可信边界。
 */
@Service
@RequiredArgsConstructor
public class SearchHistoryService {

    // 中文注释：历史表可能服务多种搜索，这里固定 drawing_search，避免图纸快查混入其他业务历史。
    static final String DRAWING_SEARCH = "drawing_search";

    private final SearchHistoryMapper searchHistoryMapper;

    public void record(Long userId, Long taskId, String queryText, int resultCount) {
        // 中文注释：检索完成后记录历史，是为了让用户后续可以按 taskId 引用当时的结果集。
        SearchHistory history = new SearchHistory();
        history.setUserId(userId);
        history.setTaskId(taskId);
        history.setQueryText(queryText);
        history.setSearchType(DRAWING_SEARCH);
        history.setResultCount(resultCount);
        searchHistoryMapper.insert(history);
    }

    public List<SearchHistoryItem> listHistory(Long userId, SearchHistoryQuery query) {
        // 中文注释：时间范围在服务层统一换算，Mapper 查询只接收明确的起止时间。
        OffsetDateTime start = startTime(query);
        OffsetDateTime end = endTime(query);
        // 中文注释：历史记录必须按 userId 隔离，避免不同用户互相看到搜索问题。
        return searchHistoryMapper.selectList(new LambdaQueryWrapper<SearchHistory>()
                        .eq(SearchHistory::getUserId, userId)
                        .eq(SearchHistory::getSearchType, DRAWING_SEARCH)
                        .like(StringUtils.hasText(query.getKeyword()), SearchHistory::getQueryText, query.getKeyword())
                        .ge(start != null, SearchHistory::getCreatedAt, start)
                        .lt(end != null, SearchHistory::getCreatedAt, end)
                        .orderByDesc(SearchHistory::getCreatedAt)
                        // 中文注释：最多返回 50 条，保证历史弹窗加载轻量且足够覆盖近期使用场景。
                        .last("limit 50"))
                .stream()
                .map(item -> new SearchHistoryItem(
                        item.getId(),
                        item.getTaskId(),
                        item.getQueryText(),
                        item.getSearchType(),
                        item.getResultCount(),
                        item.getCreatedAt()))
                .toList();
    }

    private OffsetDateTime startTime(SearchHistoryQuery query) {
        if (query.getStartDate() != null) {
            // 中文注释：显式开始日期优先级最高，用户选择日期时不再使用快捷周期。
            return query.getStartDate().atStartOfDay().atOffset(ZoneOffset.UTC);
        }
        LocalDate today = LocalDate.now();
        // 中文注释：快捷周期统一按当前日期往前推，方便前端只传 week/month 等简单值。
        return switch (StringUtils.hasText(query.getPeriod()) ? query.getPeriod() : "") {
            case "week" -> today.minusWeeks(1).atStartOfDay().atOffset(ZoneOffset.UTC);
            case "month" -> today.minusMonths(1).atStartOfDay().atOffset(ZoneOffset.UTC);
            case "quarter" -> today.minusMonths(3).atStartOfDay().atOffset(ZoneOffset.UTC);
            case "year" -> today.minusYears(1).atStartOfDay().atOffset(ZoneOffset.UTC);
            default -> null;
        };
    }

    private OffsetDateTime endTime(SearchHistoryQuery query) {
        if (query.getEndDate() == null) {
            return null;
        }
        // 中文注释：结束日期加一天后用小于号查询，才能包含用户选择当天的全部记录。
        return query.getEndDate().plusDays(1).atStartOfDay().atOffset(ZoneOffset.UTC);
    }
}
