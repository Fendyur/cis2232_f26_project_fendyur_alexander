package ca.hccis.squash.controllers;

import ca.hccis.squash.bo.BookingBO;
import org.springframework.ui.Model;
import ca.hccis.squash.repositories.BookingRepository;
import ca.hccis.squash.repositories.CodeValueRepository;
import ca.hccis.squash.util.CisUtility;

import jakarta.servlet.http.HttpSession;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.Map;

/**
 * Base controller which control general functionality in the app.
 *
 * @since 20220624
 * @author BJM
 * @modifiedby Claude (AI) 2026-12-16 Removed the /about page (Other menu) from the site
 * (sprint 5 clean up).
 * @modifiedby Claude (AI) 2026-12-16 The home page is now a booking overview: uses the
 * BookingRepository instead of the SkillsAssessmentSquashTechnicalRepository.
 */
@Controller
public class BaseController {

    private final CodeValueRepository _cvr;
    //Claude (AI) 2026-12-16 Replaced the squash assessment repository with the booking repository (home page)
    private final BookingRepository _bookingRepository;

    /**
     * Constructor injection of the repositories used by this controller.
     *
     * @param bookingRepository Booking repository (home page counts)
     * @param cvr               Code value repository
     * @author BJM
     * @since 20220624
     * @modifiedby Claude (AI) 2026-12-16 Takes the BookingRepository instead of the
     * SkillsAssessmentSquashTechnicalRepository for the booking home page.
     */
    @Autowired
    public BaseController(BookingRepository bookingRepository, CodeValueRepository cvr) {
        _bookingRepository = bookingRepository;
        _cvr = cvr;
    }

    /**
     * Send the user to the welcome view
     *
     * @param session Session (current date is set in it)
     * @param model   Model for the view
     * @return Home page view
     * @since 20220624
     * @author BJM
     * @modifiedby Claude (AI) 2026-12-16 Replaced the squash assessments chart data with the
     * number of bookings for each room type (all bookings) for the booking home page.
     */
    @RequestMapping("/")
    public String home(HttpSession session, Model model) {


        //BJM 20200602 Issue#1 Set the current date in the session
        String currentDate = CisUtility.getCurrentDate("yyyy-MM-dd");
        session.setAttribute("currentDate", currentDate);

        //Claude (AI) 2026-12-16 Number of bookings for each room type (chart and table on the home page)
        Map<String, Integer> roomBookingCounts = BookingBO.countBookingsByRoomType(_bookingRepository.findAll());
        int totalBookings = roomBookingCounts.values().stream().mapToInt(Integer::intValue).sum();
        model.addAttribute("roomBookingCounts", roomBookingCounts);
        model.addAttribute("totalBookings", totalBookings);

        return "index";
    }

    //Claude (AI) 2026-12-16 Removed the /about page (Other menu) from the site
}
