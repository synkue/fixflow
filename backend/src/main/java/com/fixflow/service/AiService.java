package com.fixflow.service;

import com.fixflow.common.PageResult;
import com.fixflow.dto.AiQaDTO;
import com.fixflow.dto.AiRecommendDTO;
import com.fixflow.entity.KnwAiRecord;
import com.fixflow.vo.AiResultVO;

import java.util.Map;

public interface AiService {
    Map<String, Object> status();

    AiResultVO recommend(AiRecommendDTO dto);

    AiResultVO qa(AiQaDTO dto);

    AiResultVO dispatchAdvice(Long orderId);

    AiResultVO summarize(Long orderId);

    PageResult<KnwAiRecord> records(long current, long size, String scene);
}
