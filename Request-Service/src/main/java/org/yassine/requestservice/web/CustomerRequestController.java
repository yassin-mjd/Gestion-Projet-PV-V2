package org.yassine.requestservice.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.yassine.requestservice.service.CustomerRequestService;
import org.yassine.requestservice.web.dto.CustomerRequestResponse;

@RestController
@RequestMapping("/api/requests")
public class CustomerRequestController {

    private final CustomerRequestService customerRequestService;

    public CustomerRequestController(CustomerRequestService customerRequestService) {
        this.customerRequestService = customerRequestService;
    }

    @GetMapping("/{id}")
    public CustomerRequestResponse getById(@PathVariable Long id) {
        return customerRequestService.findById(id);
    }
}
