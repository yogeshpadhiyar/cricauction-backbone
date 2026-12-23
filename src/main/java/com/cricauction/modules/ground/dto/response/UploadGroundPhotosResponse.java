package com.cricauction.modules.ground.dto.response;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UploadGroundPhotosResponse {
    private List<String> uploadedUrls;
}
