package com.mori.moamong.event.mapper;

import java.util.HashMap;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import com.mori.moamong.dto.Event;
import com.mori.moamong.dto.EventImage;

@Mapper
public interface EventMapper {

    // 이벤트 목록
    List<Event> selectEventList(HashMap<String, Object> map);

    // 이벤트 전체 개수 (페이징용)
    int selectEventCnt(HashMap<String, Object> map);

    // 이벤트 상세
    Event selectEvent(HashMap<String, Object> map);

    // 이벤트 등록
    int insertEvent(HashMap<String, Object> map);

    // 이벤트 수정
    int updateEvent(HashMap<String, Object> map);

    // 이벤트 이미지 목록
    List<EventImage> selectEventImageList(HashMap<String, Object> map);

    // 이벤트 이미지 등록
    int insertEventImage(HashMap<String, Object> map);

    // 이벤트 이미지 전체 삭제 (이벤트 기준)
    int deleteEventImage(HashMap<String, Object> map);

    // 메인 슬라이더용 이벤트 (진행중/예정, 썸네일 있는 것만, 최신순 6개)
    List<Event> selectMainEventList();

    // 이벤트 이미지 개별 삭제
    int deleteEventImageById(HashMap<String, Object> map);

    // 기존 이벤트 이미지 순서 변경
    int updateEventImageDisplayOrder(HashMap<String, Object> map);

    // 이벤트 숨김 (논리 삭제)
    int updateEventDelete(HashMap<String, Object> map);

}
