package com.fixflow.service;

import com.fixflow.dto.TenantUpdateDTO;

import java.io.IOException;
import java.io.OutputStream;
import java.util.Map;

public interface TenantService {
    Map<String, Object> current();

    void updateSelf(TenantUpdateDTO dto);

    void exportData(OutputStream outputStream) throws IOException;
}
