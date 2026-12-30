package com.fixflow.service;

import com.fixflow.dto.PhotoDTO;
import com.fixflow.dto.ServiceRecordDTO;
import com.fixflow.dto.SignatureDTO;
import com.fixflow.entity.SrvRecord;

import java.util.Map;

public interface ServiceRecordService {
    Map<String, Object> getByOrder(Long orderId);

    SrvRecord saveRecord(Long orderId, ServiceRecordDTO dto);

    void addPhoto(Long orderId, PhotoDTO dto);

    void saveSignature(Long orderId, SignatureDTO dto);

    void finishService(Long orderId);
}
