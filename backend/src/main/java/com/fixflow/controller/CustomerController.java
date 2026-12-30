package com.fixflow.controller;

import com.fixflow.annotation.OperationLog;
import com.fixflow.common.PageResult;
import com.fixflow.common.Result;
import com.fixflow.dto.CustomerDTO;
import com.fixflow.dto.FollowDTO;
import com.fixflow.dto.MergeDTO;
import com.fixflow.entity.CusCustomer;
import com.fixflow.entity.CusFollowRecord;
import com.fixflow.service.CustomerService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
public class CustomerController {
    private final CustomerService customerService;

    @PreAuthorize("hasAuthority('cus:customer:list')")
    @GetMapping
    public Result<PageResult<CusCustomer>> page(@RequestParam(defaultValue = "1") long current,
                                                @RequestParam(defaultValue = "10") long size,
                                                @RequestParam(required = false) String keyword,
                                                @RequestParam(required = false) String type,
                                                @RequestParam(required = false) String level) {
        return Result.ok(customerService.page(current, size, keyword, type, level));
    }

    @GetMapping("/options")
    public Result<List<Map<String, Object>>> options() {
        return Result.ok(customerService.options());
    }

    @PreAuthorize("hasAuthority('cus:customer:list')")
    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(customerService.detail(id));
    }

    @PreAuthorize("hasAuthority('cus:customer:list')")
    @GetMapping("/duplicates")
    public Result<List<CusCustomer>> duplicates(@RequestParam(required = false) String phone,
                                                @RequestParam(required = false) String name) {
        return Result.ok(customerService.duplicates(phone, name));
    }

    @PreAuthorize("hasAuthority('cus:customer:create')")
    @OperationLog(module = "客户管理", action = "新增客户")
    @PostMapping
    public Result<Map<String, Object>> create(@Valid @RequestBody CustomerDTO dto) {
        return Result.ok(Map.of("id", customerService.create(dto)));
    }

    @PreAuthorize("hasAuthority('cus:customer:edit')")
    @OperationLog(module = "客户管理", action = "编辑客户")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody CustomerDTO dto) {
        customerService.update(id, dto);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('cus:customer:delete')")
    @OperationLog(module = "客户管理", action = "删除客户")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        customerService.delete(id);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('cus:customer:list')")
    @GetMapping("/{id}/follows")
    public Result<List<CusFollowRecord>> follows(@PathVariable Long id) {
        return Result.ok(customerService.follows(id));
    }

    @PreAuthorize("hasAuthority('cus:customer:list')")
    @OperationLog(module = "客户管理", action = "新增跟进记录")
    @PostMapping("/{id}/follows")
    public Result<Map<String, Object>> addFollow(@PathVariable Long id, @Valid @RequestBody FollowDTO dto) {
        return Result.ok(Map.of("id", customerService.addFollow(id, dto)));
    }

    @PreAuthorize("hasAuthority('cus:customer:merge')")
    @OperationLog(module = "客户管理", action = "合并客户")
    @PostMapping("/merge")
    public Result<Void> merge(@Valid @RequestBody MergeDTO dto) {
        customerService.merge(dto);
        return Result.ok();
    }

    @PreAuthorize("hasAuthority('cus:customer:import')")
    @OperationLog(module = "客户管理", action = "导入客户")
    @PostMapping("/import")
    public Result<Map<String, Object>> importCsv(@RequestParam("file") MultipartFile file) throws IOException {
        return Result.ok(customerService.importCsv(file.getInputStream()));
    }

    @PreAuthorize("hasAuthority('cus:customer:export')")
    @GetMapping("/export")
    public void export(@RequestParam(required = false) String keyword, HttpServletResponse response) throws IOException {
        String csv = customerService.exportCsv(keyword);
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" +
                URLEncoder.encode("customers.csv", StandardCharsets.UTF_8));
        response.getOutputStream().write(("\uFEFF" + csv).getBytes(StandardCharsets.UTF_8));
    }
}
