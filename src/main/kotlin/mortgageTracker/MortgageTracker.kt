package mortgageTracker

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class MortgageTracker

fun main(args: Array<String>) {
    runApplication<MortgageTracker>(*args)
}
