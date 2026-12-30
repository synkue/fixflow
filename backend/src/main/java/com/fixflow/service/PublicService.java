package com.fixflow.service;

import com.fixflow.dto.PublicQueryDTO;
import com.fixflow.dto.PublicRepairDTO;
import com.fixflow.vo.PublicProgressVO;
import com.fixflow.vo.PublicRepairVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

public interface PublicService {
    Map<String, Object> tenantInfo(String tenantCode);

    Map<String, Object> captcha();

    PublicRepairVO submitRepair(String tenantCode, PublicRepairDTO dto, String ip);

    PublicProgressVO queryProgress(String tenantCode, PublicQueryDTO dto);

    Map<String, Object> deviceInfo(String tenantCode, String deviceNo);

    Map<String, Object> uploadImage(String tenantCode, String ip, MultipartFile file);
}
