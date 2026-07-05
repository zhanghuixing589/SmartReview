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

@Service
@RequiredArgsConstructor
public class SearchHistoryService {

    static final String DRAWING_SEARCH = "drawing_search";

    private final SearchHistoryMapper searchHistoryMapper;

    public void record(Long userId, Long taskId, String queryText, int resultCount) {
        SearchHistory history = new SearchHistory();
        history.setUserId(userId);
        history.setTaskId(taskId);
        history.setQueryText(queryText);
        history.setSearchType(DRAWING_SEARCH);
        history.setResultCount(resultCount);
        searchHistoryMapper.insert(history);
    }

    public List<SearchHistoryItem> listHistory(Long userId, SearchHistoryQuery query) {
        OffsetDateTime start = startTime(query);
        OffsetDateTime end = endTime(query);
        return searchHistoryMapper.selectList(new LambdaQueryWrapper<SearchHistory>()
                        .eq(SearchHistory::getUserId, userId)
                        .eq(SearchHistory::getSearchType, DRAWING_SEARCH)
                        .like(StringUtils.hasText(query.getKeyword()), SearchHistory::getQueryText, query.getKeyword())
                        .ge(start != null, SearchHistory::getCreatedAt, start)
                        .lt(end != null, SearchHistory::getCreatedAt, end)
                        .orderByDesc(SearchHistory::getCreatedAt)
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
            return query.getStartDate().atStartOfDay().atOffset(ZoneOffset.UTC);
        }
        LocalDate today = LocalDate.now();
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
        return query.getEndDate().plusDays(1).atStartOfDay().atOffset(ZoneOffset.UTC);
    }
}
